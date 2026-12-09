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

import org.eclipse.krazo.KrazoConfig;
import org.eclipse.krazo.engine.ViewEngineContextImpl;
import org.eclipse.krazo.engine.ViewEngineFinder;
import org.eclipse.krazo.engine.Viewable;
import org.eclipse.krazo.lifecycle.EventDispatcher;

import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.mvc.Models;
import jakarta.mvc.MvcContext;
import jakarta.mvc.engine.ViewEngine;
import jakarta.mvc.engine.ViewEngineException;
import jakarta.mvc.event.MvcEvent;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.ServerErrorException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.container.ResourceInfo;
import jakarta.ws.rs.core.*;
import jakarta.ws.rs.ext.MessageBodyWriter;
import jakarta.ws.rs.ext.RuntimeDelegate;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import static jakarta.ws.rs.core.Response.Status.INTERNAL_SERVER_ERROR;
import static org.eclipse.krazo.util.HttpUtil.unwrapOriginalRequest;
import static org.eclipse.krazo.util.HttpUtil.unwrapOriginalResponse;

/**
 * <p>Body writer for a {@link Viewable} instance. Looks for a
 * {@link jakarta.mvc.engine.ViewEngine} that is capable of processing the view. If no
 * engine is found, it forwards the request back to the servlet container.</p>
 *
 * <p>If {@link jakarta.mvc.Models} is available in the viewable, it is used; otherwise,
 * this class is injected via CDI. A view engine in the viewable can also bypass
 * the lookup mechanism.</p>
 *
 * <p>The charset for the response is obtained from the media type, and defaults to
 * UTF-8.</p>
 *
 * @author Santiago Pericas-Geertsen
 */
@Produces(MediaType.WILDCARD)
public class ViewableWriter implements MessageBodyWriter<jakarta.mvc.Viewable> {

    private static final Logger LOGGER = Logger.getLogger(ViewableWriter.class.getName());

    @Inject
    private Instance<Models> modelsInstance;

    @Inject
    private HttpServletRequest injectedRequest;

    @Context
    private HttpServletResponse injectedResponse;

    @Context
    private UriInfo uriInfo;

    @Context
    private ResourceInfo resourceInfo;

    @Inject
    private ViewEngineFinder engineFinder;

    @Context
    private Configuration config;

    @Inject
    private Messages messages;

    @Inject
    private Event<MvcEvent> dispatcher;

    @Inject
    private MvcContext mvc;

    @Inject
    private EventDispatcher eventDispatcher;

    @Inject
    private KrazoConfig krazoConfig;

    @Override
    public boolean isWriteable(Class<?> aClass, Type type, Annotation[] annotations, MediaType mediaType) {
        return aClass != null && jakarta.mvc.Viewable.class.isAssignableFrom(aClass);
    }

    @Override
    public long getSize(jakarta.mvc.Viewable viewable, Class<?> aClass, Type type, Annotation[] annotations, MediaType mediaType) {
        return -1;
    }

    /**
     * Searches for a suitable {@link jakarta.mvc.engine.ViewEngine} to process the view. If no engine
     * is found, is forwards the request back to the servlet container.
     */
    @Override
    public void writeTo(jakarta.mvc.Viewable entity, Class<?> aClass, Type type, Annotation[] annotations, MediaType resolvedMediaType,
                        MultivaluedMap<String, Object> headers, OutputStream out)
        throws IOException, WebApplicationException {

        // Controller results are converted to a Krazo Viewable by the ViewResponseFilter. Any other
        // jakarta.mvc.Viewable, for example one returned by an ExceptionMapper, is processed like a view
        // returned by a controller, defaulting to text/html if the response doesn't specify a media type.
        final Viewable viewable;
        if (entity instanceof Viewable krazoViewable) {
            viewable = krazoViewable;
        } else {
            viewable = new Viewable(ViewResponseFilter.appendExtensionIfRequired(entity.getView(),
                                                                                krazoConfig.getDefaultViewFileExtension()));
            resolvedMediaType = ViewResponseFilter.defaultMediaTypeIfRequired(resolvedMediaType, false);
        }

        // Find engine for this Viewable
        final ViewEngine engine = engineFinder.find(viewable);
        if (engine == null) {
            // The ServerErrorException carries no entity, so JAX-RS implementations log it at most at FINE
            LOGGER.severe(messages.get("NoViewEngine", Locale.ENGLISH, viewable));
            throw new ServerErrorException(messages.get("NoViewEngine", viewable), INTERNAL_SERVER_ERROR);
        }

        // build the full media type (including the charset) and make sure the response header is set correctly
        MediaType mediaType = buildMediaTypeWithCharset(resolvedMediaType);
        headers.putSingle(HttpHeaders.CONTENT_TYPE, mediaType);

        HttpServletRequest request = unwrapOriginalRequest(injectedRequest);
        HttpServletResponse response = unwrapOriginalResponse(injectedResponse);

        // Create wrapper for response
        final ServletOutputStream responseStream = new DelegatingServletOutputStream(out);
        final MvcHttpServletResponse responseWrapper = new MvcHttpServletResponse(response, responseStream, mediaType, headers);

        // Pass request to view engine
        try {
            // If no models in viewable, inject via CDI
            Models models = viewable.getModels();
            if (models == null) {
                models = modelsInstance.get();
            }

            // Bind EL 'mvc' object in models
            models.put("mvc", mvc);

            // Execute the view engine
            eventDispatcher.fireBeforeProcessViewEvent(engine, viewable);
            try {

                // Process view using selected engine
                engine.processView(new ViewEngineContextImpl(viewable.getView(), models, request, responseWrapper,
                                                             headers, responseStream, mediaType, uriInfo, resourceInfo, config, mvc.getLocale()));
                responseWrapper.syncResponseMetadata();

            } finally {
                eventDispatcher.fireAfterProcessViewEvent(engine, viewable);
            }

        } catch (ViewEngineException e) {
            // The ServerErrorException carries no entity, so JAX-RS implementations log it at most at FINE
            LOGGER.log(Level.SEVERE, e, () -> String.format("Unable to process view '%s' with %s",
                                                            viewable.getView(), engineName(engine)));
            throw new ServerErrorException(INTERNAL_SERVER_ERROR, e);
        } finally {
            responseWrapper.getWriter().flush();
        }
    }

    private static String engineName(ViewEngine engine) {
        Class<?> clazz = engine.getClass();
        // Weld client proxies extend the bean class
        return clazz.getName().endsWith("$$_WeldClientProxy") ? clazz.getSuperclass().getName() : clazz.getName();
    }

    private static MediaType buildMediaTypeWithCharset(MediaType mediaType) {
        if(mediaType != null) {
            return mediaType.getParameters().get(MediaType.CHARSET_PARAMETER) == null
                ? mediaType.withCharset(StandardCharsets.UTF_8.name())
                : mediaType;
        }
        return MediaType.TEXT_HTML_TYPE.withCharset(StandardCharsets.UTF_8.name());
    }

    /**
     * Implementation of {@link ServletOutputStream} which delegate all write operations
     * to an underlying {@link OutputStream} provided by JAX-RS.
     */
    private static class DelegatingServletOutputStream extends ServletOutputStream {

        private final OutputStream out;

        public DelegatingServletOutputStream(OutputStream out) {
            this.out = out;
        }

        @Override
        public void write(final int b) throws IOException {
            out.write(b);
        }

        @Override
        public void write(final byte[] b) throws IOException {
            out.write(b);
        }

        @Override
        public void write(final byte[] b, final int off, final int len) throws IOException {
            out.write(b, off, len);
        }

        @Override
        public boolean isReady() {
            return false;
        }

        @Override
        public void setWriteListener(WriteListener writeListener) {
            throw new UnsupportedOperationException("Not supported");
        }
    }

    /**
     * Implementation of {@link HttpServletResponseWrapper} which returns custom
     * output streams and writers.
     */
    private static class MvcHttpServletResponse extends HttpServletResponseWrapper {

        private final ServletOutputStream responseStream;
        private final MultivaluedMap<String, Object> responseHeaders;
        private final MediaType initialMediaType;
        private PrintWriter responseWriter;

        public MvcHttpServletResponse(HttpServletResponse response, ServletOutputStream responseStream, MediaType mediaType,
            MultivaluedMap<String, Object> responseHeaders) {

            super(response);
            this.responseStream = responseStream;
            this.responseHeaders = responseHeaders;
            this.initialMediaType = mediaType;

            // initialize content-type and character set from JAX-RS header map
            super.setContentType(mediaType.toString());
            copyHeadersToServletResponse();

        }

        @Override
        public ServletOutputStream getOutputStream() {
            if (responseWriter != null) {
                throw new IllegalStateException("Calling getOutputStream() after getWriter() is not allowed. ");
            }
            return responseStream;
        }

        @Override
        public void setContentType(String type) {
            if (shouldIgnoreJspContentTypeOverride(type)) {
                return;
            }

            super.setContentType(type);
            String effectiveContentType = super.getContentType();
            if (effectiveContentType == null) {
                effectiveContentType = type;
            }

            MediaType mediaType = MediaType.valueOf(effectiveContentType);
            responseHeaders.putSingle(HttpHeaders.CONTENT_TYPE, mediaType);

            // update charset in JAX-RS header map
            String charset = mediaType.getParameters().get(MediaType.CHARSET_PARAMETER);
            if (charset != null) {
                syncCharsetToHeaderMap(charset);
            }

        }

        @Override
        public void setHeader(String name, String value) {
            if (handleContentTypeHeaderOverride(name, value)) {
                return;
            }

            super.setHeader(name, value);
        }

        @Override
        public void addHeader(String name, String value) {
            if (handleContentTypeHeaderOverride(name, value)) {
                return;
            }

            super.addHeader(name, value);
        }

        @Override
        public void setCharacterEncoding(String charset) {

            super.setCharacterEncoding(charset);

            // update charset in JAX-RS header map
            syncCharsetToHeaderMap(charset);

        }

        private void syncCharsetToHeaderMap(String charset) {

            MediaType mediaType = (MediaType) responseHeaders.getFirst(HttpHeaders.CONTENT_TYPE);
            if (mediaType == null) {
                mediaType = MediaType.TEXT_HTML_TYPE;  // should actually never happen
            }

            responseHeaders.putSingle(HttpHeaders.CONTENT_TYPE, mediaType.withCharset(charset));

        }

        private boolean shouldIgnoreJspContentTypeOverride(String type) {
            if (type == null || initialMediaType == null) {
                return false;
            }

            MediaType requested = MediaType.valueOf(type);
            return !MediaType.TEXT_HTML_TYPE.isCompatible(initialMediaType)
                    && MediaType.TEXT_HTML_TYPE.isCompatible(requested);
        }

        private boolean handleContentTypeHeaderOverride(String name, String value) {
            if (!HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(name)) {
                return false;
            }

            setContentType(value);
            return true;
        }

        private void copyHeadersToServletResponse() {
            responseHeaders.forEach((name, values) -> {
                if (HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(name) || values == null || values.isEmpty()) {
                    return;
                }

                boolean first = true;
                for (Object value : values) {
                    String headerValue = serializeHeaderValue(value);
                    if (first) {
                        super.setHeader(name, headerValue);
                        first = false;
                    } else {
                        super.addHeader(name, headerValue);
                    }
                }
            });
        }

        private void syncResponseMetadata() {
            Object contentType = responseHeaders.getFirst(HttpHeaders.CONTENT_TYPE);
            if (contentType != null) {
                setContentType(String.valueOf(contentType));
            }

            // The headers were already copied before rendering. Once the view has committed
            // the response (a JSP forward always does), the container ignores header changes,
            // so only copy them again while they can still take effect.
            if (!isCommitted()) {
                copyHeadersToServletResponse();
            }
        }

        private String serializeHeaderValue(Object value) {
            if (value == null) {
                return null;
            }

            RuntimeDelegate.HeaderDelegate<Object> delegate = getHeaderDelegate(value);
            if (delegate != null) {
                return delegate.toString(value);
            }

            return String.valueOf(value);
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        private RuntimeDelegate.HeaderDelegate<Object> getHeaderDelegate(Object value) {
            try {
                return (RuntimeDelegate.HeaderDelegate<Object>) RuntimeDelegate.getInstance()
                        .createHeaderDelegate((Class) value.getClass());
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }

        @Override
        public PrintWriter getWriter() throws IOException {
            if (responseWriter == null) {
                String characterEncoding = getCharacterEncoding();
                responseWriter = new PrintWriter(new OutputStreamWriter(this.responseStream, characterEncoding));
            }
            return responseWriter;
        }

        /**
         * Flushes what the view engine has written into the JAX-RS entity stream, without
         * committing the servlet response. Committing it here would send the status line before
         * the JAX-RS implementation writes the status of the response, so a view rendered with
         * 400 or 404, for example by an exception mapper, would be sent with 200.
         */
        @Override
        public void flushBuffer() throws IOException {
            if (responseWriter != null) {
                responseWriter.flush();
            }
        }
    }
}
