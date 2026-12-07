/*
 * Copyright (c) 2026 Eclipse Krazo committers and contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package org.eclipse.krazo.resteasy.cdi;

import jakarta.annotation.Priority;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.Extension;
import jakarta.enterprise.inject.spi.ObserverMethod;
import jakarta.enterprise.inject.spi.ProcessAnnotatedType;
import jakarta.enterprise.inject.spi.ProcessInjectionTarget;
import jakarta.enterprise.inject.spi.WithAnnotations;
import jakarta.enterprise.inject.spi.configurator.AnnotatedFieldConfigurator;
import jakarta.enterprise.inject.spi.configurator.AnnotatedMethodConfigurator;
import jakarta.enterprise.inject.spi.configurator.AnnotatedTypeConfigurator;
import jakarta.inject.Inject;
import jakarta.mvc.Controller;
import jakarta.mvc.binding.MvcBinding;
import jakarta.ws.rs.CookieParam;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.MatrixParam;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import java.lang.annotation.Annotation;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * <p>Makes {@link MvcBinding} work on controller fields and setters with the enhanced CDI support of
 * RESTEasy 7, which is enabled by default.</p>
 *
 * <p>With the enhanced CDI support, RESTEasy adds {@link Inject} to the parameter fields and setters of
 * resource classes, and CDI injects them using only the qualifiers of the injection point. The parameter
 * converters then don't see {@link MvcBinding}, so Krazo cannot apply its binding rules, and an invalid
 * value fails the request.</p>
 *
 * <p>This extension removes {@link Inject} from such members of controllers again, and lets
 * {@link MvcBindingInjectionTarget} inject them with all their annotations. It does nothing for
 * controllers RESTEasy didn't add {@link Inject} to, for example if the enhanced CDI support is disabled
 * or not available, in which case RESTEasy injects these members itself.</p>
 */
public class MvcBindingInjectionExtension implements Extension {

    private static final Logger log = Logger.getLogger(MvcBindingInjectionExtension.class.getName());

    /**
     * Runs after the observers of RESTEasy, which use the default priority.
     */
    private static final int PRIORITY = ObserverMethod.DEFAULT_PRIORITY + 1000;

    static final Set<Class<? extends Annotation>> PARAM_ANNOTATIONS = Set.of(
            FormParam.class, QueryParam.class, PathParam.class,
            HeaderParam.class, CookieParam.class, MatrixParam.class
    );

    private final Set<Class<?>> controllers = ConcurrentHashMap.newKeySet();

    <T> void removeParamInjection(@Observes @Priority(PRIORITY) @WithAnnotations(Controller.class)
                                  ProcessAnnotatedType<T> event) {

        final AnnotatedTypeConfigurator<T> type = event.configureAnnotatedType();
        boolean removed = false;

        for (AnnotatedFieldConfigurator<? super T> field : type.fields()) {
            if (isInjectedMvcBinding(field.getAnnotated())) {
                field.remove(annotation -> annotation.annotationType() == Inject.class);
                removed = true;
            }
        }
        for (AnnotatedMethodConfigurator<? super T> method : type.methods()) {
            if (isInjectedMvcBinding(method.getAnnotated())) {
                method.remove(annotation -> annotation.annotationType() == Inject.class);
                removed = true;
            }
        }

        if (removed) {
            final Class<T> javaClass = event.getAnnotatedType().getJavaClass();
            log.log(Level.FINE, "Injecting @MvcBinding members of {0} with Krazo", javaClass.getName());
            controllers.add(javaClass);
        }

    }

    <T> void injectMvcBindings(@Observes @Priority(PRIORITY) ProcessInjectionTarget<T> event) {
        if (controllers.contains(event.getAnnotatedType().getJavaClass())) {
            event.setInjectionTarget(new MvcBindingInjectionTarget<>(event.getInjectionTarget(), event.getAnnotatedType()));
        }
    }

    private static boolean isInjectedMvcBinding(Annotated annotated) {
        return annotated.isAnnotationPresent(Inject.class)
                && annotated.isAnnotationPresent(MvcBinding.class)
                && PARAM_ANNOTATIONS.stream().anyMatch(annotated::isAnnotationPresent);
    }

}
