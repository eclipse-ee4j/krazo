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
package org.eclipse.krazo;

import org.eclipse.krazo.asset.AssetPaths;
import org.eclipse.krazo.cdi.RedirectScopeManager;
import org.eclipse.krazo.jaxrs.JaxRsContext;
import org.eclipse.krazo.security.CsrfTokenStrategy;
import org.eclipse.krazo.security.SessionCsrfTokenStrategy;

import jakarta.inject.Inject;
import jakarta.mvc.MvcContext;
import jakarta.mvc.engine.ViewEngine;
import jakarta.mvc.form.FormMethodOverwriter;
import jakarta.mvc.security.Csrf;
import jakarta.ws.rs.core.Configuration;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * This class encapsulates the effective runtime configuration. All methods
 * will return either the explicitly configured configuration value or the default
 * value.
 *
 * @author Christian Kaltepoth
 */
public class KrazoConfig {

    private static final Logger LOG = Logger.getLogger(KrazoConfig.class.getName());

    /**
     * The invalid property values that have already been logged. The properties are read for every
     * request, so each invalid value is only logged once.
     */
    private static final Set<String> LOGGED_INVALID_VALUES = ConcurrentHashMap.newKeySet();

    @Inject
    @JaxRsContext
    private Configuration config;

    public Csrf.CsrfOptions getCsrfOptions() {
        // default as defined in the spec
        return getEnumProperty(Csrf.CSRF_PROTECTION, Csrf.CsrfOptions.class, Csrf.CsrfOptions.IMPLICIT);
    }

    public CsrfTokenStrategy getCsrfTokenStrategy() {

        Object value = config.getProperty(Properties.CSRF_TOKEN_STRATEGY);
        if (value instanceof CsrfTokenStrategy) {
            return (CsrfTokenStrategy) value;
        }

        // default
        return new SessionCsrfTokenStrategy.Builder()
            .headerName(getCsrfHeaderName())
            .build();

    }

    public String getDefaultViewFileExtension() {
        Object value = config.getProperty(ViewEngine.VIEW_EXTENSION);
        if (value instanceof String) {
            return (String) value;
        }
        return null;
    }

    public String getCsrfHeaderName() {

        Object value = config.getProperty(Csrf.CSRF_HEADER_NAME);
        if (value != null) {
            return value.toString();
        }

        return Csrf.DEFAULT_CSRF_HEADER_NAME;

    }

    public String getRedirectScopeCookieName() {
        Object value = config.getProperty(Properties.REDIRECT_SCOPE_COOKIE_NAME);
        if (value instanceof String) {
            return (String) value;
        }
        return RedirectScopeManager.DEFAULT_COOKIE_NAME;
    }

    public String getRedirectScopeAttributeName() {
        Object value = config.getProperty(Properties.REDIRECT_SCOPE_QUERY_PARAM_NAME);
        if (value instanceof String) {
            return (String) value;
        }
        return RedirectScopeManager.DEFAULT_QUERY_PARAM_NAME;
    }

    public FormMethodOverwriter.Options getFormMethodOverwriteOption() {
        return getEnumProperty(FormMethodOverwriter.FORM_METHOD_OVERWRITE, FormMethodOverwriter.Options.class,
            FormMethodOverwriter.Options.ENABLED);
    }

    public String getFormMethodOverwriteField() {
        final Object value = config.getProperty(FormMethodOverwriter.HIDDEN_FIELD_NAME);
        if (value instanceof String) {
            return String.valueOf(value);
        }

        return FormMethodOverwriter.DEFAULT_HIDDEN_FIELD_NAME;
    }

    /**
     * Returns the asset folder, configured with {@link MvcContext#ASSET_FOLDER}, normalized to start and end with
     * a slash.
     *
     * @return the asset folder.
     */
    public String getAssetFolder() {
        final Object value = config.getProperty(MvcContext.ASSET_FOLDER);
        return AssetPaths.normalizeFolder(value instanceof String ? (String) value : MvcContext.DEFAULT_ASSET_FOLDER);
    }

    /**
     * Returns the path below the application path at which assets are served, configured with
     * {@link Properties#ASSET_PATH}, without leading and trailing slashes.
     *
     * @return the asset path.
     */
    public String getAssetPath() {
        final Object value = config.getProperty(Properties.ASSET_PATH);
        String path = value instanceof String ? (String) value : Properties.DEFAULT_ASSET_PATH;
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path.isEmpty() ? Properties.DEFAULT_ASSET_PATH : path;
    }

    /**
     * Reads an enum-typed property. Besides an enum constant, the property may be set to the name of
     * a constant as a string (ignoring case and surrounding whitespace), as is the case for example
     * with init parameters in {@code web.xml}. Any other value is logged as a warning and the default
     * value is used instead.
     */
    private <E extends Enum<E>> E getEnumProperty(String name, Class<E> type, E defaultValue) {
        final Object value = config.getProperty(name);
        if (value == null) {
            return defaultValue;
        }

        if (type.isInstance(value)) {
            return type.cast(value);
        }

        if (value instanceof String) {
            final String text = ((String) value).trim();
            for (E constant : type.getEnumConstants()) {
                if (constant.name().equalsIgnoreCase(text)) {
                    return constant;
                }
            }
        }

        if (LOGGED_INVALID_VALUES.add(name + "=" + value)) {
            LOG.log(Level.WARNING, "Property {0} is set to \"{1}\" ({2}), which is not one of {3}. "
                    + "Using the default value {4} instead.",
                new Object[] {name, value, value.getClass().getName(), Arrays.toString(type.getEnumConstants()),
                    defaultValue});
        }
        return defaultValue;
    }
}
