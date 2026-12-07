/*
 * Copyright (c) 2022, 2026 Eclipse Krazo committers and contributors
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

import jakarta.annotation.Priority;
import jakarta.interceptor.Interceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Unwraps a Weld-generated client proxy around the original {@code HttpServletRequest} or
 * {@code HttpServletResponse} instance.
 *
 * <p>Krazo injects the {@code HttpServletRequest} with CDI, so with Weld it gets a client proxy.
 * Some containers fail to recognise that proxy as one of their own request objects when it is
 * passed to a {@code RequestDispatcher}: Open Liberty requires its {@code IExtendedRequest},
 * and Jetty fails with "could not find ServletContextRequest". This unwrapper passes the
 * contextual instance behind the proxy instead. It applies with both RESTEasy and Jersey.</p>
 *
 * <p>Weld is accessed by reflection, so Krazo does not depend on it.</p>
 *
 * @author Maarten Mulders
 * @since 3.0.2
 */
@Priority(Interceptor.Priority.PLATFORM_BEFORE + 2)
public class WeldHttpCommunicationUnwrapper implements HttpCommunicationUnwrapper {

    private static final String WELD_CLIENT_PROXY = "org.jboss.weld.proxy.WeldClientProxy"; //$NON-NLS-1$
    private static final String WELD_CLIENT_PROXY_METADATA = "org.jboss.weld.proxy.WeldClientProxy$Metadata"; //$NON-NLS-1$

    @Override
    public boolean supports(Object obj) {
        if (obj == null) {
            return false;
        }

        try {
            Class<?> weldClientProxyClass = Class.forName(WELD_CLIENT_PROXY, false, obj.getClass().getClassLoader());
            return weldClientProxyClass.isInstance(obj);
        } catch (ClassNotFoundException cnfe) {
            return false;
        }
    }

    @Override
    public HttpServletRequest unwrapRequest(HttpServletRequest obj, Class<HttpServletRequest> type) {
        return type.cast(getContextualInstance(obj));
    }

    @Override
    public HttpServletResponse unwrapResponse(HttpServletResponse obj, Class<HttpServletResponse> type) {
        return type.cast(getContextualInstance(obj));
    }

    /**
     * Invokes {@code WeldClientProxy#getMetadata()#getContextualInstance()} on the given proxy.
     */
    private static Object getContextualInstance(Object proxy) {
        try {
            ClassLoader classLoader = proxy.getClass().getClassLoader();

            Class<?> weldClientProxyClass = Class.forName(WELD_CLIENT_PROXY, false, classLoader);
            Method getMetadataMethod = weldClientProxyClass.getDeclaredMethod("getMetadata"); //$NON-NLS-1$
            Object metadata = getMetadataMethod.invoke(proxy);

            Class<?> metadataClass = Class.forName(WELD_CLIENT_PROXY_METADATA, false, classLoader);
            Method getContextualInstanceMethod = metadataClass.getDeclaredMethod("getContextualInstance"); //$NON-NLS-1$
            return getContextualInstanceMethod.invoke(metadata);
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException("Encountered exception when unwrapping Weld proxy " + proxy.getClass().getName(), e);
        }
    }
}
