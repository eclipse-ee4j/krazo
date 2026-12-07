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
package org.eclipse.krazo.resteasy.validation;

import org.jboss.resteasy.plugins.validation.ValidatorContextResolverCDI;
import org.jboss.resteasy.spi.validation.GeneralValidatorCDI;

import jakarta.ws.rs.ext.ContextResolver;

/**
 * Resolves our own {@link GeneralValidatorCDI}, which ignores all validation requests for MVC controllers.
 * RESTEasy uses it to validate CDI managed resources right after injecting them, while
 * {@link KrazoValidationResolver} covers the validation before invoking a resource method.
 */
public class KrazoValidationResolverCDI implements ContextResolver<GeneralValidatorCDI> {

    @Override
    public GeneralValidatorCDI getContext(Class<?> aClass) {

        // get the real RESTEasy validator
        GeneralValidatorCDI wrapped = new ValidatorContextResolverCDI().getContext(aClass);

        // only delegate to wrapped validator for regular JAX-RS requests
        return new KrazoGeneralValidator(wrapped);

    }

}
