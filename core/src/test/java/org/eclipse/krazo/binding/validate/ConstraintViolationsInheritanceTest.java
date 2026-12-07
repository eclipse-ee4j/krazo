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
package org.eclipse.krazo.binding.validate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Set;

import jakarta.mvc.binding.MvcBinding;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.FormParam;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Annotations on fields declared in a superclass of the validated bean must be found,
 * so that {@link MvcBinding} applies to inherited fields as well.
 */
public class ConstraintViolationsInheritanceTest {

    private static Validator validator;

    @BeforeClass
    public static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    public void inheritedFieldAnnotationsAreFound() {
        assertAgeViolation(new ChildForm());
    }

    @Test
    public void inheritedFieldAnnotationsAreFoundAcrossSeveralLevels() {
        assertAgeViolation(new GrandChildForm());
    }

    private static void assertAgeViolation(BaseForm form) {
        form.age = 12;

        final Set<ConstraintViolation<BaseForm>> violations = validator.validate(form);
        assertEquals(1, violations.size());

        final ConstraintViolationMetadata metadata = ConstraintViolations.getMetadata(violations.iterator().next());
        assertTrue("@MvcBinding should be found on inherited field 'age'", metadata.hasAnnotation(MvcBinding.class));
        assertEquals("age", metadata.getParamName().orElse(null));
    }

    public static class BaseForm {

        @MvcBinding
        @FormParam("age")
        @Min(18)
        Integer age;

    }

    public static class ChildForm extends BaseForm {
    }

    public static class GrandChildForm extends ChildForm {
    }

}
