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
import jakarta.servlet.http.HttpServletResponse;
import org.easymock.EasyMock;
import org.eclipse.krazo.util.HttpUtil;
import org.jboss.weld.proxy.WeldClientProxy;
import org.junit.Test;

import java.lang.reflect.Proxy;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class WeldHttpCommunicationUnwrapperTest {

    private final WeldHttpCommunicationUnwrapper unwrapper = new WeldHttpCommunicationUnwrapper();

    @Test
    public void supportsWeldClientProxiesOnly() {
        HttpServletRequest request = EasyMock.createMock(HttpServletRequest.class);

        assertTrue(unwrapper.supports(weldProxy(HttpServletRequest.class, request)));
        assertFalse(unwrapper.supports(request));
        assertFalse(unwrapper.supports(null));
    }

    @Test
    public void unwrapsRequestToContextualInstance() {
        HttpServletRequest request = EasyMock.createMock(HttpServletRequest.class);
        HttpServletRequest proxy = weldProxy(HttpServletRequest.class, request);

        assertSame(request, unwrapper.unwrapRequest(proxy, HttpServletRequest.class));
    }

    @Test
    public void unwrapsResponseToContextualInstance() {
        HttpServletResponse response = EasyMock.createMock(HttpServletResponse.class);
        HttpServletResponse proxy = weldProxy(HttpServletResponse.class, response);

        assertSame(response, unwrapper.unwrapResponse(proxy, HttpServletResponse.class));
    }

    @Test
    public void isRegisteredInCore() {
        HttpServletRequest request = EasyMock.createMock(HttpServletRequest.class);
        HttpServletRequest proxy = weldProxy(HttpServletRequest.class, request);

        // without krazo-resteasy on the classpath, as with Jersey
        assertSame(request, HttpUtil.unwrapOriginalRequest(proxy));
        assertSame(request, HttpUtil.unwrapOriginalRequest(request));
    }

    /**
     * Creates an object like a Weld client proxy: it implements the given type and
     * {@link WeldClientProxy}, and its metadata returns the given contextual instance.
     */
    private static <T> T weldProxy(Class<T> type, T contextualInstance) {
        WeldClientProxy.Metadata metadata = () -> contextualInstance;
        Object proxy = Proxy.newProxyInstance(
            WeldHttpCommunicationUnwrapperTest.class.getClassLoader(),
            new Class<?>[] {type, WeldClientProxy.class},
            (p, method, args) -> {
                if (method.getName().equals("getMetadata")) {
                    return metadata;
                }
                return method.invoke(contextualInstance, args);
            });
        return type.cast(proxy);
    }
}
