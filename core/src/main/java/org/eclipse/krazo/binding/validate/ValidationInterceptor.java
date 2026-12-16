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
package org.eclipse.krazo.binding.validate;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import jakarta.mvc.MvcContext;
import jakarta.mvc.binding.MvcBinding;
import jakarta.mvc.binding.ValidationError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.executable.ExecutableValidator;
import org.eclipse.krazo.binding.BindingResultImpl;
import org.eclipse.krazo.binding.ConstraintViolationTranslator;
import org.eclipse.krazo.binding.ValidationErrorImpl;
import org.eclipse.krazo.cdi.Internal;

import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * CDI backed interceptor to handle validation and binding issues.
 *
 * @author Dmytro Maidaniuk
 * @author Christian Kaltepoth
 */
@Interceptor
@ValidationInterceptorBinding
@Priority(Interceptor.Priority.LIBRARY_BEFORE)
public class ValidationInterceptor {

    private static final Logger log = Logger.getLogger(ValidationInterceptor.class.getName());

    @Inject
    @Internal
    private ValidatorFactory validatorFactory;

    @Inject
    private ConstraintViolationTranslator violationTranslator;

    @Inject
    private MvcContext mvcContext;

    @Inject
    private BindingResultImpl bindingResult;

    @AroundInvoke
    public Object validateMethodInvocation(InvocationContext ctx) throws Exception {

        Object resource = ctx.getTarget();
        Method method = ctx.getMethod();

        log.log(Level.FINE, "Starting validation for controller method: {0}#{1}", new Object[]{
                resource.getClass().getName(), method.getName()
        });

        Validator validator = createValidator();
        ExecutableValidator executableValidator = validator.forExecutables();

        Set<ConstraintViolation<Object>> unhandledViolations = new LinkedHashSet<>();

        // validate controller property parameters
        unhandledViolations.addAll(processViolations(ctx,
                validator.validate(resource)
        ));

        // validate controller method parameters
        unhandledViolations.addAll(processViolations(ctx,
                executableValidator.validateParameters(resource, method, ctx.getParameters())
        ));

        // Violations of constraints without @MvcBinding are not reported via the BindingResult. As the native
        // validation of the Jakarta REST runtime is disabled for controllers, we must fail here just like it
        // would do, so that the controller is never invoked with invalid input.
        if (!unhandledViolations.isEmpty()) {
            log.log(Level.FINE, "Rejecting invocation due to {0} constraint violations without @MvcBinding",
                    unhandledViolations.size());
            throw new ConstraintViolationException(unhandledViolations);
        }

        // execute method
        Object result = ctx.proceed();

        // TODO: Does this make sense? Nobody will be able to handle these. Remove?
        processViolations(ctx,
                executableValidator.validateReturnValue(resource, method, result)
        );

        return result;

    }

    /**
     * Creates the validator for controllers. If the factory hides MVC bindings of controllers from validation
     * with {@link MvcBindingTraversableResolver}, the validator uses its delegate, so they are validated here.
     */
    private Validator createValidator() {
        if (validatorFactory.getTraversableResolver() instanceof MvcBindingTraversableResolver resolver) {
            return validatorFactory.usingContext()
                    .traversableResolver(resolver.getDelegate())
                    .getValidator();
        }
        return validatorFactory.getValidator();
    }

    /**
     * Adds violations of constraints on elements annotated with {@link MvcBinding} to the {@link BindingResultImpl}
     * and returns all remaining violations, which the caller has to handle.
     */
    private Set<ConstraintViolation<Object>> processViolations(InvocationContext ctx,
                                                               Set<ConstraintViolation<Object>> violations) {

        Set<ConstraintViolation<Object>> unhandledViolations = new LinkedHashSet<>();

        // nothing to do in this case
        if (violations.isEmpty()) {
            return unhandledViolations;
        }

        log.log(Level.FINE, "Validation found {0} constraint violations...", violations.size());

        Set<ValidationError> validationErrors = new LinkedHashSet<>();

        for (ConstraintViolation<Object> violation : violations) {

            ConstraintViolationMetadata metadata = ConstraintViolations.getMetadata(violation);

            // MVC bindings
            if (metadata.hasAnnotation(MvcBinding.class)) {

                String paramName = metadata.getParamName().orElse(null);
                if (paramName == null) {
                    log.log(Level.WARNING, "Cannot resolve paramName for violation: {0}", violation);
                }

                boolean hasBindingError = paramName != null && !paramName.isEmpty() &&
                        bindingResult.getErrors(paramName).size() > 0;

                // if there was a binding error, not the user's input but the default value got validated
                if (!hasBindingError) {

                    String message = violationTranslator.translate(violation, mvcContext.getLocale());

                    validationErrors.add(new ValidationErrorImpl(violation, paramName, message));

                }

            }

            // plain Bean Validation constraints which are not handled by MVC binding
            else {
                unhandledViolations.add(violation);
            }

        }

        // update BindingResult
        if (!validationErrors.isEmpty()) {
            log.log(Level.FINE, "Adding {0} validation errors to binding result", validationErrors.size());
            bindingResult.addValidationErrors(validationErrors);
        }

        return unhandledViolations;

    }

}
