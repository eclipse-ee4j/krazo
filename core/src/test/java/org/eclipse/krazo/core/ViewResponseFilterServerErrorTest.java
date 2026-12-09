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
package org.eclipse.krazo.core;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.ServerErrorException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import org.easymock.EasyMock;
import org.eclipse.krazo.KrazoConfig;
import org.eclipse.krazo.lifecycle.RequestLifecycle;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * The 500s that {@link ViewResponseFilter} throws for mistakes in a controller carry no entity, so
 * JAX-RS implementations don't log them. The filter logs them itself.
 */
public class ViewResponseFilterServerErrorTest {

    public static class Controller {
        public void noView() {
        }

        public Object nullView() {
            return null;
        }
    }

    @Test
    public void voidControllerWithoutViewIsLogged() throws Exception {
        LogRecord record = filterAndExpectServerError("noView", null);
        assertTrue(record.getMessage(), record.getMessage().startsWith("Void controller and no @View annotation in"));
        assertTrue(record.getMessage(), record.getMessage().contains("Controller.noView()"));
    }

    @Test
    public void entityWithNullToStringIsLogged() throws Exception {
        Object entity = new Object() {
            @Override
            public String toString() {
                return null;
            }
        };
        LogRecord record = filterAndExpectServerError("nullView", entity);
        assertTrue(record.getMessage(), record.getMessage().startsWith("Entity conversion to string return null in"));
        assertTrue(record.getMessage(), record.getMessage().contains("Controller.nullView()"));
    }

    private LogRecord filterAndExpectServerError(String methodName, Object entity) throws Exception {
        Method method = Controller.class.getMethod(methodName);

        RequestLifecycle requestLifecycle = EasyMock.createMock(RequestLifecycle.class);
        expect(requestLifecycle.isControllerExecuted()).andReturn(true);
        expect(requestLifecycle.getControllerMethod()).andReturn(method);

        ContainerResponseContext responseContext = EasyMock.createNiceMock(ContainerResponseContext.class);
        expect(responseContext.getEntity()).andReturn(entity).anyTimes();

        HttpServletRequest request = EasyMock.createNiceMock(HttpServletRequest.class);
        KrazoConfig krazoConfig = EasyMock.createNiceMock(KrazoConfig.class);
        replay(requestLifecycle, responseContext, request, krazoConfig);

        ViewResponseFilter filter = new ViewResponseFilter();
        setField(filter, "request", request);
        setField(filter, "requestLifecycle", requestLifecycle);
        setField(filter, "krazoConfig", krazoConfig);
        setField(filter, "messages", new Messages());

        try (LogCapture log = new LogCapture(ViewResponseFilter.class)) {
            try {
                filter.filter(EasyMock.createNiceMock(ContainerRequestContext.class), responseContext);
                fail("Expected a ServerErrorException");
            } catch (ServerErrorException e) {
                assertEquals(500, e.getResponse().getStatus());
            }
            LogRecord record = log.records().stream()
                    .filter(r -> r.getLevel() == Level.SEVERE)
                    .reduce((a, b) -> { throw new AssertionError("More than one SEVERE record"); })
                    .orElseThrow(() -> new AssertionError("Nothing was logged at SEVERE"));
            return record;
        }
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
