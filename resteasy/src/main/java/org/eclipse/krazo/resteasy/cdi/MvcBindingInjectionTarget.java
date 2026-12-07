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

import jakarta.enterprise.context.spi.CreationalContext;
import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.AnnotatedField;
import jakarta.enterprise.inject.spi.AnnotatedMethod;
import jakarta.enterprise.inject.spi.AnnotatedType;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.enterprise.inject.spi.InjectionTarget;
import jakarta.mvc.binding.MvcBinding;
import org.jboss.resteasy.core.ResteasyContext;
import org.jboss.resteasy.spi.HttpRequest;
import org.jboss.resteasy.spi.HttpResponse;
import org.jboss.resteasy.spi.ResteasyProviderFactory;
import org.jboss.resteasy.spi.ValueInjector;

import java.beans.Introspector;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletionStage;

/**
 * Injects the controller fields and setters annotated with {@link MvcBinding} after the controller has been
 * injected by CDI. The values are extracted by RESTEasy using all annotations of the member, so that
 * Krazo's parameter converters see {@link MvcBinding}.
 *
 * @param <T> the controller type
 * @see MvcBindingInjectionExtension
 */
class MvcBindingInjectionTarget<T> implements InjectionTarget<T> {

    private final InjectionTarget<T> delegate;

    private final List<Annotated> members = new ArrayList<>();

    private volatile List<MemberInjector> injectors;

    MvcBindingInjectionTarget(InjectionTarget<T> delegate, AnnotatedType<T> type) {
        this.delegate = delegate;
        for (AnnotatedField<? super T> field : type.getFields()) {
            if (isMvcBinding(field)) {
                members.add(field);
            }
        }
        for (AnnotatedMethod<? super T> method : type.getMethods()) {
            if (isMvcBinding(method) && method.getParameters().size() == 1) {
                members.add(method);
            }
        }
    }

    @Override
    public void inject(T instance, CreationalContext<T> ctx) {
        delegate.inject(instance, ctx);

        // controllers are only created while RESTEasy processes a request
        final HttpRequest request = ResteasyContext.getContextData(HttpRequest.class);
        if (request != null) {
            final HttpResponse response = ResteasyContext.getContextData(HttpResponse.class);
            for (MemberInjector injector : injectors()) {
                injector.inject(instance, request, response);
            }
        }
    }

    @Override
    public void postConstruct(T instance) {
        delegate.postConstruct(instance);
    }

    @Override
    public void preDestroy(T instance) {
        delegate.preDestroy(instance);
    }

    @Override
    public T produce(CreationalContext<T> ctx) {
        return delegate.produce(ctx);
    }

    @Override
    public void dispose(T instance) {
        delegate.dispose(instance);
    }

    @Override
    public Set<InjectionPoint> getInjectionPoints() {
        return delegate.getInjectionPoints();
    }

    private List<MemberInjector> injectors() {
        List<MemberInjector> result = injectors;
        if (result == null) {
            final ResteasyProviderFactory factory = ResteasyProviderFactory.getInstance();
            result = new ArrayList<>();
            for (Annotated member : members) {
                result.add(member instanceof AnnotatedField<?> field
                        ? new FieldInjector(field.getJavaMember(), factory)
                        : new SetterInjector(((AnnotatedMethod<?>) member).getJavaMember(), factory));
            }
            injectors = result;
        }
        return result;
    }

    private static boolean isMvcBinding(Annotated annotated) {
        return annotated.isAnnotationPresent(MvcBinding.class)
                && MvcBindingInjectionExtension.PARAM_ANNOTATIONS.stream().anyMatch(annotated::isAnnotationPresent);
    }

    private abstract static class MemberInjector {

        private final ValueInjector extractor;

        MemberInjector(ValueInjector extractor) {
            this.extractor = extractor;
        }

        void inject(Object instance, HttpRequest request, HttpResponse response) {
            Object value = extractor.inject(request, response, false);
            if (value instanceof CompletionStage<?> stage) {
                value = stage.toCompletableFuture().join();
            }
            try {
                set(instance, value);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new IllegalStateException("Cannot inject " + member(), e);
            }
        }

        abstract Member member();

        abstract void set(Object instance, Object value) throws IllegalAccessException, InvocationTargetException;

    }

    private static class FieldInjector extends MemberInjector {

        private final Field field;

        FieldInjector(Field field, ResteasyProviderFactory factory) {
            super(factory.getInjectorFactory().createParameterExtractor(field.getDeclaringClass(), field,
                    field.getName(), field.getType(), field.getGenericType(), field.getAnnotations(), factory));
            this.field = field;
            field.setAccessible(true);
        }

        @Override
        Member member() {
            return field;
        }

        @Override
        void set(Object instance, Object value) throws IllegalAccessException {
            field.set(instance, value);
        }

    }

    private static class SetterInjector extends MemberInjector {

        private final Method setter;

        SetterInjector(Method setter, ResteasyProviderFactory factory) {
            super(factory.getInjectorFactory().createParameterExtractor(setter.getDeclaringClass(), setter,
                    propertyName(setter), setter.getParameterTypes()[0], setter.getGenericParameterTypes()[0],
                    setter.getAnnotations(), factory));
            this.setter = setter;
            setter.setAccessible(true);
        }

        @Override
        Member member() {
            return setter;
        }

        @Override
        void set(Object instance, Object value) throws IllegalAccessException, InvocationTargetException {
            setter.invoke(instance, value);
        }

        private static String propertyName(Method setter) {
            final String name = setter.getName();
            return name.startsWith("set") && name.length() > 3 ? Introspector.decapitalize(name.substring(3)) : name;
        }

    }

}
