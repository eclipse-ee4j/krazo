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

import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

import jakarta.interceptor.InvocationContext;
import jakarta.mvc.MvcContext;
import jakarta.mvc.binding.MvcBinding;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.QueryParam;

import org.easymock.EasyMock;
import org.eclipse.krazo.binding.BindingResultImpl;
import org.eclipse.krazo.binding.ConstraintViolationTranslator;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for {@link ValidationInterceptor}. Violations of constraints on elements annotated with
 * {@link MvcBinding} are reported via the binding result, all others must prevent the invocation of the
 * controller, as the Jakarta REST runtime would do.
 */
public class ValidationInterceptorTest {

    public static class Form {

        @MvcBinding
        @FormParam("name")
        @Size(max = 5)
        private String name;

        @FormParam("code")
        @Size(max = 5)
        private String code;

        @MvcBinding
        @FormParam("tags")
        private List<@Size(max = 3) String> tags;

        public Form(String name, String code) {
            this(name, code, List.of());
        }

        public Form(String name, String code, List<String> tags) {
            this.name = name;
            this.code = code;
            this.tags = tags;
        }

    }

    public static class SearchController {

        boolean invoked;

        @QueryParam("page")
        @Max(10)
        Integer page;

        public String search(@Size(max = 5) @QueryParam("q") String q,
                             @MvcBinding @Size(max = 5) @QueryParam("r") String r) {
            invoked = true;
            return "results.jsp";
        }

        public String submit(@Valid @BeanParam Form form) {
            invoked = true;
            return "results.jsp";
        }

        public String tags(@MvcBinding @QueryParam("tags") List<@Size(max = 3) String> tags) {
            invoked = true;
            return "results.jsp";
        }

    }

    private ValidationInterceptor interceptor;
    private BindingResultImpl bindingResult;
    private SearchController controller;

    @Before
    public void setUp() throws Exception {

        ValidatorFactory validatorFactory = Validation.buildDefaultValidatorFactory();

        ConstraintViolationTranslator translator = new ConstraintViolationTranslator();
        setField(translator, "validatorFactory", validatorFactory);

        MvcContext mvcContext = EasyMock.createMock(MvcContext.class);
        expect(mvcContext.getLocale()).andReturn(Locale.ENGLISH).anyTimes();
        replay(mvcContext);

        bindingResult = new BindingResultImpl();

        interceptor = new ValidationInterceptor();
        setField(interceptor, "validatorFactory", validatorFactory);
        setField(interceptor, "violationTranslator", translator);
        setField(interceptor, "mvcContext", mvcContext);
        setField(interceptor, "bindingResult", bindingResult);

        controller = new SearchController();

    }

    @Test
    public void validInputInvokesController() throws Exception {

        Object result = interceptor.validateMethodInvocation(search("abc", "def"));

        assertEquals("results.jsp", result);
        assertTrue("Controller should have been invoked", controller.invoked);
        assertFalse("No binding errors expected", bindingResult.isFailed());

    }

    @Test
    public void mvcBindingViolationIsReportedViaBindingResult() throws Exception {

        Object result = interceptor.validateMethodInvocation(search("abc", "toolongvalue"));

        assertEquals("results.jsp", result);
        assertTrue("Controller should have been invoked", controller.invoked);
        assertEquals(1, bindingResult.getErrors("r").size());

    }

    @Test
    public void parameterViolationWithoutMvcBindingRejectsInvocation() throws Exception {

        assertRejected(search("toolongvalue", "def"));
        assertTrue("No errors expected for 'q' in binding result", bindingResult.getErrors("q").isEmpty());

    }

    @Test
    public void mixedViolationsRejectInvocation() throws Exception {

        assertRejected(search("toolongvalue", "toolongvalue"));

    }

    @Test
    public void controllerFieldViolationWithoutMvcBindingRejectsInvocation() throws Exception {

        controller.page = 11;

        assertRejected(search("abc", "def"));

    }

    @Test
    public void beanParamMvcBindingViolationIsReportedViaBindingResult() throws Exception {

        Object result = interceptor.validateMethodInvocation(submit(new Form("toolongvalue", "abc")));

        assertEquals("results.jsp", result);
        assertTrue("Controller should have been invoked", controller.invoked);
        assertEquals(1, bindingResult.getErrors("name").size());

    }

    @Test
    public void beanParamViolationWithoutMvcBindingRejectsInvocation() throws Exception {

        assertRejected(submit(new Form("abc", "toolongvalue")));
        assertTrue("No errors expected for 'code' in binding result", bindingResult.getErrors("code").isEmpty());

    }

    @Test
    public void mvcBindingContainerElementViolationIsReportedViaBindingResult() throws Exception {

        Object result = interceptor.validateMethodInvocation(tags(List.of("abc", "toolong")));

        assertEquals("results.jsp", result);
        assertTrue("Controller should have been invoked", controller.invoked);
        assertEquals(1, bindingResult.getErrors("tags").size());

    }

    @Test
    public void beanParamMvcBindingContainerElementViolationIsReportedViaBindingResult() throws Exception {

        Object result = interceptor.validateMethodInvocation(submit(new Form("abc", "abc", List.of("toolong"))));

        assertEquals("results.jsp", result);
        assertTrue("Controller should have been invoked", controller.invoked);
        assertEquals(1, bindingResult.getErrors("tags").size());

    }

    private void assertRejected(InvocationContext ctx) throws Exception {

        try {
            interceptor.validateMethodInvocation(ctx);
            fail("Expected a ConstraintViolationException");
        } catch (ConstraintViolationException e) {
            assertEquals(1, e.getConstraintViolations().size());
        }

        assertFalse("Controller must not be invoked with invalid input", controller.invoked);

    }

    private InvocationContext search(String q, String r) throws Exception {
        return invocationContext(SearchController.class.getMethod("search", String.class, String.class), q, r);
    }

    private InvocationContext submit(Form form) throws Exception {
        return invocationContext(SearchController.class.getMethod("submit", Form.class), form);
    }

    private InvocationContext tags(List<String> tags) throws Exception {
        return invocationContext(SearchController.class.getMethod("tags", List.class), tags);
    }

    private InvocationContext invocationContext(Method method, Object... params) throws Exception {

        InvocationContext ctx = EasyMock.createMock(InvocationContext.class);
        expect(ctx.getTarget()).andReturn(controller).anyTimes();
        expect(ctx.getMethod()).andReturn(method).anyTimes();
        expect(ctx.getParameters()).andReturn(params).anyTimes();
        expect(ctx.proceed()).andAnswer(() -> method.invoke(controller, params)).anyTimes();
        replay(ctx);

        return ctx;

    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

}
