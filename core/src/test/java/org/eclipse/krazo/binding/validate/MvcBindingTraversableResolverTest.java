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
import static org.junit.Assert.assertSame;

import java.util.Set;
import java.util.stream.Collectors;

import jakarta.mvc.Controller;
import jakarta.mvc.binding.MvcBinding;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * {@link MvcBindingTraversableResolver} hides {@link MvcBinding} properties of controllers, declared or
 * inherited, from validators configured with it, while its delegate still validates them.
 */
public class MvcBindingTraversableResolverTest {

    private static ValidatorFactory factory;

    @BeforeClass
    public static void setUp() {
        factory = Validation.byDefaultProvider().configure()
                .traversableResolver(new MvcBindingTraversableResolver())
                .buildValidatorFactory();
    }

    @AfterClass
    public static void tearDown() {
        factory.close();
    }

    @Test
    public void hidesMvcBindingsOfController() {
        assertEquals(Set.of("plain"), invalidProperties(factory.getValidator(), new DeclaringController()));
    }

    @Test
    public void hidesInheritedMvcBindingsOfController() {
        assertEquals(Set.of("plain"), invalidProperties(factory.getValidator(), new InheritingController()));
    }

    @Test
    public void hidesMvcBindingsOfHybridController() {
        assertEquals(Set.of("plain"), invalidProperties(factory.getValidator(), new HybridController()));
    }

    @Test
    public void validatesMvcBindingsOfOtherBeans() {
        assertEquals(Set.of("age", "getterAge", "plain"),
                invalidProperties(factory.getValidator(), new FormBean()));
    }

    @Test
    public void delegateValidatesMvcBindingsOfController() {
        MvcBindingTraversableResolver resolver = (MvcBindingTraversableResolver) factory.getTraversableResolver();
        Validator validator = factory.usingContext().traversableResolver(resolver.getDelegate()).getValidator();
        assertEquals(Set.of("age", "getterAge", "plain"), invalidProperties(validator, new DeclaringController()));
        assertEquals(Set.of("age", "getterAge", "plain"), invalidProperties(validator, new InheritingController()));
    }

    @Test
    public void usesGivenDelegate() {
        MvcBindingTraversableResolver defaults = new MvcBindingTraversableResolver();
        MvcBindingTraversableResolver resolver = new MvcBindingTraversableResolver(defaults);
        assertSame(defaults, resolver.getDelegate());
    }

    @Test(expected = NullPointerException.class)
    public void rejectsNullDelegate() {
        new MvcBindingTraversableResolver(null);
    }

    private static Set<String> invalidProperties(Validator validator, Object bean) {
        return validator.validate(bean).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    public static class FormBean {

        @MvcBinding
        @FormParam("age")
        @Min(18)
        Integer age = 1;

        @NotNull
        String plain;

        @MvcBinding
        @FormParam("getterAge")
        @Min(18)
        public Integer getGetterAge() {
            return 1;
        }
    }

    @Controller
    @Path("declaring")
    public static class DeclaringController {

        @MvcBinding
        @FormParam("age")
        @Min(18)
        Integer age = 1;

        @NotNull
        String plain;

        @MvcBinding
        @FormParam("getterAge")
        @Min(18)
        public Integer getGetterAge() {
            return 1;
        }
    }

    @Controller
    @Path("inheriting")
    public static class InheritingController extends FormBean {
    }

    @Path("hybrid")
    public static class HybridController extends FormBean {

        @POST
        @Controller
        public String submit() {
            return "view.jsp";
        }
    }

}
