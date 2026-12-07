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

import static org.eclipse.krazo.util.PropertyUtils.getProperty;

/**
 * This class encapsulates the effective runtime configuration. All methods
 * will return either the explicitly configured configuration value or the default
 * value.
 *
 * <p>All properties are read with {@link org.eclipse.krazo.util.PropertyUtils}, which logs the
 * lookups, converts values of another type where possible (for example the name of an enum
 * constant as a string), and logs a warning for values it cannot use.</p>
 *
 * @author Christian Kaltepoth
 */
public class KrazoConfig {

    @Inject
    @JaxRsContext
    private Configuration config;

    public Csrf.CsrfOptions getCsrfOptions() {
        // default as defined in the spec
        return getProperty(config, Csrf.CSRF_PROTECTION, Csrf.CsrfOptions.class, Csrf.CsrfOptions.IMPLICIT);
    }

    public CsrfTokenStrategy getCsrfTokenStrategy() {

        CsrfTokenStrategy strategy = getProperty(config, Properties.CSRF_TOKEN_STRATEGY, CsrfTokenStrategy.class, null);
        if (strategy != null) {
            return strategy;
        }

        // default
        return new SessionCsrfTokenStrategy.Builder()
            .headerName(getCsrfHeaderName())
            .build();

    }

    public String getDefaultViewFileExtension() {
        return getProperty(config, ViewEngine.VIEW_EXTENSION, String.class, null);
    }

    public String getCsrfHeaderName() {
        return getProperty(config, Csrf.CSRF_HEADER_NAME, String.class, Csrf.DEFAULT_CSRF_HEADER_NAME);
    }

    public String getRedirectScopeCookieName() {
        return getProperty(config, Properties.REDIRECT_SCOPE_COOKIE_NAME, String.class,
            RedirectScopeManager.DEFAULT_COOKIE_NAME);
    }

    public String getRedirectScopeAttributeName() {
        return getProperty(config, Properties.REDIRECT_SCOPE_QUERY_PARAM_NAME, String.class,
            RedirectScopeManager.DEFAULT_QUERY_PARAM_NAME);
    }

    public FormMethodOverwriter.Options getFormMethodOverwriteOption() {
        return getProperty(config, FormMethodOverwriter.FORM_METHOD_OVERWRITE, FormMethodOverwriter.Options.class,
            FormMethodOverwriter.Options.ENABLED);
    }

    public String getFormMethodOverwriteField() {
        return getProperty(config, FormMethodOverwriter.HIDDEN_FIELD_NAME, String.class,
            FormMethodOverwriter.DEFAULT_HIDDEN_FIELD_NAME);
    }

    /**
     * Returns the asset folder, configured with {@link MvcContext#ASSET_FOLDER}, normalized to start and end with
     * a slash.
     *
     * @return the asset folder.
     */
    public String getAssetFolder() {
        return AssetPaths.normalizeFolder(
            getProperty(config, MvcContext.ASSET_FOLDER, String.class, MvcContext.DEFAULT_ASSET_FOLDER));
    }

    /**
     * Returns the path below the application path at which assets are served, configured with
     * {@link Properties#ASSET_PATH}, without leading and trailing slashes.
     *
     * @return the asset path.
     */
    public String getAssetPath() {
        String path = getProperty(config, Properties.ASSET_PATH, String.class, Properties.DEFAULT_ASSET_PATH);
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path.isEmpty() ? Properties.DEFAULT_ASSET_PATH : path;
    }
}
