/*
 * Copyright (c) 2018, 2026 Eclipse Krazo committers and contributors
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
package org.eclipse.krazo.resteasy.validation;

import org.jboss.resteasy.spi.HttpRequest;
import org.jboss.resteasy.spi.InjectorFactory;
import org.jboss.resteasy.spi.validation.GeneralValidatorCDI;
import org.eclipse.krazo.util.AnnotationUtils;

import jakarta.mvc.Controller;
import java.lang.reflect.Method;

/**
 * Custom implementation of {@link GeneralValidatorCDI} which will ignore all
 * validation requests for MVC controllers. Krazo validates controllers itself,
 * so that constraint violations are reported in {@link jakarta.mvc.binding.BindingResult}.
 *
 * <p>RESTEasy validates resources in two places: before invoking a resource method, and,
 * for CDI managed resources, right after injecting them. Both must ignore controllers.</p>
 *
 * @author Christian Kaltepoth
 */
class KrazoGeneralValidator implements GeneralValidatorCDI {

    private final GeneralValidatorCDI delegate;

    KrazoGeneralValidator(GeneralValidatorCDI delegate) {
        this.delegate = delegate;
    }

    @Override
    public boolean isValidatable(Class<?> clazz) {
        return !isController(clazz) && delegate.isValidatable(clazz);
    }

    @Override
    public boolean isValidatable(Class<?> clazz, InjectorFactory injectorFactory) {
        return !isController(clazz) && delegate.isValidatable(clazz, injectorFactory);
    }

    @Override
    public boolean isValidatableFromCDI(Class<?> clazz) {
        return !isController(clazz) && delegate.isValidatableFromCDI(clazz);
    }

    @Override
    public boolean isMethodValidatable(Method method) {
        // method is validatable when either class or method is annotated.
        boolean mvcControllerMethod = AnnotationUtils.hasAnnotationOnClassOrMethod(method, Controller.class);

        return !mvcControllerMethod && delegate.isMethodValidatable(method);

    }

    @Override
    public void validate(HttpRequest request, Object object, Class<?>... groups) {
        delegate.validate(request, object, groups);
    }

    @Override
    public void validateAllParameters(HttpRequest request, Object object, Method method, Object[] parameterValues, Class<?>... groups) {
        delegate.validateAllParameters(request, object, method, parameterValues, groups);
    }

    @Override
    public void validateReturnValue(HttpRequest request, Object object, Method method, Object returnValue, Class<?>... groups) {
        delegate.validateReturnValue(request, object, method, returnValue, groups);
    }

    @Override
    public void checkViolations(HttpRequest request) {
        delegate.checkViolations(request);
    }

    @Override
    public void checkViolationsfromCDI(HttpRequest request) {
        delegate.checkViolationsfromCDI(request);
    }

    @Override
    public void checkForConstraintViolations(HttpRequest request, Exception e) {
        delegate.checkForConstraintViolations(request, e);
    }

    private static boolean isController(Class<?> clazz) {
        return AnnotationUtils.hasAnnotation(clazz, Controller.class);
    }

}
