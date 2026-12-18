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
package org.eclipse.krazo.tck.jetty;

import org.eclipse.krazo.tck.AbstractArchiveProvider;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.WebArchive;
import org.jboss.shrinkwrap.resolver.api.maven.Maven;

import java.io.File;

/**
 * BaseArchiveProvider implementation for running the TCK against Eclipse Jetty.
 *
 * The archive gets krazo-jetty and its dependencies resolved the way an application
 * would get them, without the dependency management of this project.
 */
public class JettyArchiveProvider extends AbstractArchiveProvider {

    @Override
    public WebArchive getBaseArchive() {
        return ShrinkWrap.create(WebArchive.class)
            .addAsLibraries(resolveKrazoJetty());
    }

    private File[] resolveKrazoJetty() {
        final String version = System.getProperty("krazo.version");
        if (version == null || version.isBlank()) {
            throw new IllegalStateException("System property krazo.version is not set");
        }
        return Maven.configureResolver()
            .withRemoteRepo(getSnapshotRepository())
            .resolve("org.eclipse.krazo:krazo-jetty:" + version)
            .withTransitivity()
            .asFile();
    }

}
