/*
 * Copyright (c) 2014-2015 Oracle and/or its affiliates. All rights reserved.
 * Copyright (c) 2018, 2026 Eclipse Krazo committers and contributors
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
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.mvc.Controller;
import jakarta.mvc.View;
import jakarta.mvc.event.ControllerRedirectEvent;
import jakarta.mvc.event.MvcEvent;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.ServerErrorException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.*;
import org.eclipse.krazo.KrazoConfig;
import org.eclipse.krazo.engine.Viewable;
import org.eclipse.krazo.event.ControllerRedirectEventImpl;
import org.eclipse.krazo.lifecycle.RequestLifecycle;

import java.lang.reflect.Method;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static jakarta.ws.rs.core.Response.Status.*;
import static org.eclipse.krazo.cdi.KrazoCdiExtension.isEventObserved;
import static org.eclipse.krazo.util.AnnotationUtils.getAnnotation;
import static org.eclipse.krazo.util.PathUtils.noPrefix;
import static org.eclipse.krazo.util.PathUtils.noStartingSlash;

/**
 * <p>A JAX-RS response filter that fires a {@link jakarta.mvc.event.AfterControllerEvent}
 * event. It also verifies the static return type of the controller method is correct,
 * and ensures that the entity is a {@link Viewable} to be processed by
 * {@link ViewableWriter}.</p>
 *
 * <p>The class uses {@link jakarta.ws.rs.core.Request} which implements the algorithm in
 * Section 3.8 of the JAX-RS specification to compute the final Content-Type when
 * the method returns void (no entity). If unable to compute the final Content-Type,
 * e.g. if the controller method is not annotated by {@code @Produces}, it defaults to
 * {@code text/html}. If the method does not return void (has an entity), the computation
 * of the Content-Type is done by JAX-RS and is available via {@code responseContext}.</p>
 *
 * <p>Given that this filter is annotated with {@link Controller}, it
 * will be called after every controller method returns. Priority is set to
 * {@link jakarta.ws.rs.Priorities#ENTITY_CODER} which means it will be executed
 * after user-defined response filters (response filters are sorted in reverse order).</p>
 *
 * @author Santiago Pericas-Geertsen
 */
@Controller
@Priority(Priorities.ENTITY_CODER)
public class ViewResponseFilter implements ContainerResponseFilter {

    private static final Logger LOGGER = Logger.getLogger(ViewResponseFilter.class.getName());

    private static final String FILTER_EXECUTED_KEY = ViewResponseFilter.class.getName() + ".EXECUTED";

    private static final String REDIRECT = "redirect:";

    @Context
    private UriInfo uriInfo;

    @Context
    private ResourceInfo resourceInfo;

    @Inject
    private HttpServletRequest request;

    @Inject
    private Event<MvcEvent> dispatcher;

    @Inject
    private Messages messages;

    @Inject
    private KrazoConfig krazoConfig;

    @Inject
    private RequestLifecycle requestLifecycle;

    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) {

        // For some reason Jersey 2.28 executes our filter twice, resulting in weird side effects.
        // Therefore, we ensure that our filter is executed only once for each request.
        if (request.getAttribute(FILTER_EXECUTED_KEY) != null) {
            return;
        } else {
            request.setAttribute(FILTER_EXECUTED_KEY, true);
        }

        // the following code should only execute for the controller happy path
        if (!requestLifecycle.isControllerExecuted()) {
            return;
        }

        final Method method = requestLifecycle.getControllerMethod();
        final Class<?> returnType = method.getReturnType();

        LOGGER.log(Level.FINE, "Filter response for controller: {0}#{1}", new Object[] { method.getDeclaringClass().getName(), method.getName() });

        // Wrap entity type into Viewable, possibly looking at @View
        Object entity = responseContext.getEntity();
        final Class<?> entityType = entity != null ? entity.getClass() : null;
        if (entityType == null) {       // NO_CONTENT
            View an = getAnnotation(method, View.class);
            if (an == null) {
                an = getAnnotation(method.getDeclaringClass(), View.class);
            }
            if (an != null) {
                MediaType contentType = selectVariant(requestContext.getRequest(), resourceInfo);
                if (contentType == null) {
                    contentType = MediaType.TEXT_HTML_TYPE;     // default
                }
                responseContext.setEntity(new Viewable(appendExtensionIfRequired(an.value())), null, contentType);
                // If the entity is null the status will be set to 204 by Jersey. For void methods we need to
                // set the status to 200 unless no other status was set by e.g. throwing an Exception.

                if (responseContext.getStatusInfo().getStatusCode() == Response.Status.NO_CONTENT.getStatusCode()) {
                    responseContext.setStatusInfo(Response.Status.OK);
                }

            } else if (returnType == Void.TYPE) {
                throw serverError("VoidControllerNoView", method);
            }
        } else {
            final String view = appendExtensionIfRequired(entity instanceof jakarta.mvc.Viewable viewable ? viewable.getView() : entity.toString());
            if (view == null) {
                throw serverError("EntityToStringNull", method);
            }
            responseContext.setEntity(new Viewable(view), null,
                    controllerMediaType(responseContext.getMediaType(), hasProduces(resourceInfo),
                            requestLifecycle.isControllerMediaTypeSet()));
        }

        // Redirect logic, entity must be a Viewable if not null
        entity = responseContext.getEntity();
        if (entity != null) {
            final String view = appendExtensionIfRequired(((Viewable) entity).getView());
            final String uri = uriInfo.getBaseUri() + noStartingSlash(noPrefix(view, REDIRECT));
            if (view.startsWith(REDIRECT)) {
                responseContext.setStatusInfo(SEE_OTHER);
                responseContext.getHeaders().putSingle(HttpHeaders.LOCATION, uri);
                responseContext.setEntity(null);
            }
        }

        // Fire ControllerRedirectEvent event
        if (isEventObserved(ControllerRedirectEvent.class)) {
            final int status = responseContext.getStatus();
            if (status == SEE_OTHER.getStatusCode() || status == MOVED_PERMANENTLY.getStatusCode()
                    || status == FOUND.getStatusCode() || status == TEMPORARY_REDIRECT.getStatusCode()) {
                final ControllerRedirectEventImpl event = new ControllerRedirectEventImpl();
                event.setUriInfo(uriInfo);
                event.setResourceInfo(resourceInfo);
                event.setLocation(URI.create(responseContext.getHeaderString(HttpHeaders.LOCATION)));
                event.setContainerRequestContext(requestContext);
                event.setContainerResponseContext(responseContext);
                dispatcher.fire(event);
            }
        }
    }

    /*
     * The ServerErrorException carries no entity, so JAX-RS implementations log it at most at FINE.
     * Log the mistake in the application here, in English whatever the request's locale.
     */
    private ServerErrorException serverError(String key, Method method) {
        LOGGER.severe(messages.get(key, Locale.ENGLISH, method));
        return new ServerErrorException(messages.get(key, method), INTERNAL_SERVER_ERROR);
    }

    private String appendExtensionIfRequired(String viewName) {
        return appendExtensionIfRequired(viewName, krazoConfig.getDefaultViewFileExtension());
    }

    /*
     * Append to view name default extension if one available and applicable.
     */
    static String appendExtensionIfRequired(String viewName, String defaultExtension) {
        if (viewName == null || viewName.startsWith(REDIRECT)
                || defaultExtension == null || defaultExtension.length() == 0
        || viewName.contains(".")) {
            return viewName;
        }

        String resultView = viewName;
        if (defaultExtension.contains(".")) {
            resultView += defaultExtension;
        }
        else if (!viewName.contains(".")) {
            resultView += "." + defaultExtension;
        }
        return resultView;
    }

    private static boolean hasProduces(ResourceInfo resourceInfo) {
        return resourceInfo.getResourceMethod().getAnnotation(Produces.class) != null
                || getAnnotation(resourceInfo.getResourceClass(), Produces.class) != null;
    }

    /*
     * The media type of a view returned by a controller. Controllers without @Produces produce text/html, as if
     * they declared @Produces("text/html"), which is what Jersey does through KrazoModelProcessor. Other runtimes
     * like RESTEasy negotiate the media type of a String or Viewable from the Accept header instead, and would
     * send the view as application/xml for Accept: application/xml. So without @Produces, only a media type
     * set explicitly on a Response returned by the controller is kept.
     */
    static MediaType controllerMediaType(MediaType mediaType, boolean hasProduces, boolean mediaTypeSet) {
        if (hasProduces) {
            return mediaType;
        }
        if (!mediaTypeSet) {
            return MediaType.TEXT_HTML_TYPE;
        }
        return defaultMediaTypeIfRequired(mediaType, false);
    }

    /*
     * Controllers without @Produces default to text/html. Jersey applies this default through
     * KrazoModelProcessor, but other runtimes like RESTEasy pick a fallback media type for requests
     * accepting any type, e.g. application/octet-stream for a wildcard Accept header. Replace such fallbacks,
     * but keep a media type explicitly set by the controller.
     */
    static MediaType defaultMediaTypeIfRequired(MediaType mediaType, boolean hasProduces) {
        if (hasProduces) {
            return mediaType;
        }
        if (mediaType == null || mediaType.isWildcardType() || mediaType.isWildcardSubtype()
                || MediaType.APPLICATION_OCTET_STREAM_TYPE.isCompatible(mediaType)) {
            return MediaType.TEXT_HTML_TYPE;
        }
        return mediaType;
    }

    private static MediaType selectVariant(Request request, ResourceInfo resourceInfo) {

        Produces produces = resourceInfo.getResourceMethod().getAnnotation(Produces.class);
        if (produces == null) {
            produces = getAnnotation(resourceInfo.getResourceClass(), Produces.class);
        }

        if (produces != null) {

            List<Variant> variants = Arrays.stream(produces.value())
                    .map((String mt) -> Variant.mediaTypes(MediaType.valueOf(mt)).build().get(0))
                    .collect(Collectors.toList());

            Variant variant = request.selectVariant(variants);
            if (variant != null) {
                return variant.getMediaType();
            }

        }

        return null;

    }

}
