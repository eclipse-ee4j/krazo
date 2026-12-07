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
package org.eclipse.krazo.asset;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.servlet.ServletContext;
import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.krazo.KrazoConfig;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Date;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serves the static assets of the application from the asset folder, at the URIs created by
 * {@link jakarta.mvc.MvcContext#asset(String)}.
 *
 * <p>The filter runs before resource matching, so assets are served without a resource class, and after
 * pre-matching filters of the application with a higher priority, such as authentication filters.</p>

 *
 * @see AssetPaths
 */
@PreMatching
@Priority(Priorities.USER)
@RequestScoped
public class AssetFilter implements ContainerRequestFilter {

    private static final Logger log = Logger.getLogger(AssetFilter.class.getName());

    @Inject
    private KrazoConfig krazoConfig;

    @Inject
    private ServletContext servletContext;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {

        String method = requestContext.getMethod();
        if (!HttpMethod.GET.equals(method) && !HttpMethod.HEAD.equals(method)) {
            return;
        }

        String path = requestContext.getUriInfo().getPath(false);
        if (path.startsWith("/")) {
            path = path.substring(1);
        }
        String prefix = krazoConfig.getAssetPath() + "/";
        if (!path.startsWith(prefix) && !path.equals(krazoConfig.getAssetPath())) {
            return;
        }

        String encodedAssetPath = path.length() > prefix.length() ? path.substring(prefix.length()) : "";
        Optional<String> resourcePath = AssetPaths.resolve(encodedAssetPath, krazoConfig.getAssetFolder());
        URL resource = resourcePath.isPresent() ? servletContext.getResource(resourcePath.get()) : null;

        if (resource == null || isFolder(resourcePath.get(), resource)) {
            log.log(Level.FINE, "No asset found for: {0}", path);
            requestContext.abortWith(Response.status(Response.Status.NOT_FOUND).build());
            return;
        }

        requestContext.abortWith(serve(requestContext, resourcePath.get(), resource));

    }

    private Response serve(ContainerRequestContext requestContext, String resourcePath, URL resource) throws IOException {

        URLConnection connection = resource.openConnection();
        long lastModified = connection.getLastModified();

        if (lastModified > 0) {
            Response.ResponseBuilder notModified = requestContext.getRequest()
                    .evaluatePreconditions(new Date(lastModified));
            if (notModified != null) {
                return notModified.build();
            }
        }

        Response.ResponseBuilder builder = Response.ok(connection.getInputStream(), mediaType(resourcePath));
        if (lastModified > 0) {
            builder.lastModified(new Date(lastModified));
        }
        return builder.build();

    }

    private String mediaType(String resourcePath) {
        String mimeType = servletContext.getMimeType(resourcePath.substring(resourcePath.lastIndexOf('/') + 1));
        return mimeType != null ? mimeType : MediaType.APPLICATION_OCTET_STREAM;
    }

    private boolean isFolder(String resourcePath, URL resource) {
        // some containers return the file itself for a file, so only paths below the given path count as children
        String folder = resourcePath + "/";
        Set<String> children = servletContext.getResourcePaths(folder);
        if (children != null && children.stream().anyMatch(child -> child.startsWith(folder))) {
            return true;
        }
        if ("file".equals(resource.getProtocol())) {
            try {
                return Files.isDirectory(Paths.get(resource.toURI()));
            } catch (URISyntaxException | IllegalArgumentException e) {
                return false;
            }
        }
        return false;
    }

}
