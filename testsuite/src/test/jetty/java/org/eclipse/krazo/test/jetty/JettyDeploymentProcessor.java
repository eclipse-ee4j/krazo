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
package org.eclipse.krazo.test.jetty;

import org.eclipse.jetty.ee11.webapp.WebAppContext;
import org.eclipse.jetty.util.component.LifeCycle;
import org.jboss.arquillian.container.jetty.embedded_12_1_ee11.WebAppContextProcessor;
import org.jboss.arquillian.core.spi.LoadableExtension;
import org.jboss.shrinkwrap.api.Archive;

import java.net.URISyntaxException;
import java.util.List;
import java.util.Optional;

/**
 * Makes a deployment to embedded Jetty behave as on a Jetty server.
 *
 * <p>The test JVM is the Jetty server, so the deployments see its classpath. This processor</p>
 * <ul>
 *     <li>makes them load classes from WEB-INF first, as on a server. The Arquillian adapter loads
 *     them from the test JVM first, and its classloaderBehavior setting can't be set from
 *     arquillian.xml;</li>
 *     <li>hides Krazo, the Jakarta MVC API and the Jakarta REST API from them, which the tests use
 *     as clients but a server doesn't have. Shared with the deployments, the Jakarta REST API
 *     would keep the Jersey of the first deployment as its RuntimeDelegate;</li>
 *     <li>removes the Weld context id the adapter sets. Weld's {@code CDI.current()} only
 *     finds a container without one, and Jersey needs it to find the BeanManager.</li>
 * </ul>
 *
 * <p>The testsuite and the TCK runner have the same copy of this class.</p>
 */
public class JettyDeploymentProcessor implements WebAppContextProcessor {

    private static final String WELD_CONTEXT_ID_KEY = "WELD_CONTEXT_ID_KEY";

    /**
     * A class of each jar to hide, if the test JVM has it.
     */
    private static final List<String> CLIENT_CLASSES = List.of(
        "org.eclipse.krazo.binding.convert.MvcConverter",
        "jakarta.mvc.Controller",
        "jakarta.ws.rs.core.Response"
    );

    @Override
    public void process(WebAppContext webAppContext, Archive<?> archive) {
        webAppContext.setParentLoaderPriority(false);

        // Jetty loads jakarta.* classes from the server first unless they are left out
        webAppContext.getProtectedClassMatcher().add("-jakarta.mvc.", "-jakarta.ws.rs.");
        for (String className : CLIENT_CLASSES) {
            locationOf(className).ifPresent(webAppContext.getHiddenClassMatcher()::add);
        }

        // The adapter sets the Weld context id after the processors have run
        webAppContext.addEventListener(new LifeCycle.Listener() {
            @Override
            public void lifeCycleStarting(LifeCycle event) {
                webAppContext.getInitParams().remove(WELD_CONTEXT_ID_KEY);
            }
        });
    }

    private static Optional<String> locationOf(String className) {
        try {
            Class<?> type = Class.forName(className, false, JettyDeploymentProcessor.class.getClassLoader());
            return Optional.of(type.getProtectionDomain().getCodeSource().getLocation().toURI().toString());
        } catch (ClassNotFoundException e) {
            return Optional.empty();
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Can't find the jar of " + className, e);
        }
    }

    /**
     * Registers {@link JettyDeploymentProcessor} with Arquillian.
     */
    public static class Extension implements LoadableExtension {

        @Override
        public void register(ExtensionBuilder builder) {
            builder.service(WebAppContextProcessor.class, JettyDeploymentProcessor.class);
        }

    }

}
