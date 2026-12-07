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
package org.eclipse.krazo.util;

import jakarta.ws.rs.core.Configuration;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utility methods for properties.
 *
 * @author Santiago Pericas-Geertsen
 */
public final class PropertyUtils {

    private static final Logger LOG = Logger.getLogger(PropertyUtils.class.getName());

    /**
     * Search for a property and return a default value if not found. Value
     * returned is of same type as default value.
     *
     * <p>If the property is set to a value of another type, it is converted to the type of
     * the default value where possible: a {@link String} such as {@code "true"} or {@code "42"}
     * (as set with an init parameter in {@code web.xml}) to a {@link Boolean}, {@link Integer}
     * or {@link Long}, and any value to a {@link String}. If that is not possible, a warning is
     * logged and the default value is returned.</p>
     *
     * @param config configuration to search for property.
     * @param name property name.
     * @param defaultValue default value.
     * @param <T> type of default and return value.
     * @return property or default value.
     */
    @SuppressWarnings("unchecked")
    public static <T> T getProperty(Configuration config, String name, T defaultValue) {
        final Object value = config.getProperty(name);

        if (value == null) {
            LOG.fine(() -> "Property " + name + " is not set, using the default value " + defaultValue);
            return defaultValue;
        }

        if (defaultValue == null || defaultValue.getClass().isInstance(value)) {
            LOG.fine(() -> "Property " + name + " is set to " + value);
            return (T) value;
        }

        final Object converted = convert(value, defaultValue.getClass());
        if (converted == null) {
            LOG.log(Level.WARNING, "Property {0} is set to \"{1}\" ({2}), which cannot be converted to {3}. "
                    + "Using the default value {4} instead.",
                new Object[] {name, value, value.getClass().getName(), defaultValue.getClass().getName(), defaultValue});
            return defaultValue;
        }

        LOG.fine(() -> "Property " + name + " is set to " + value + ", converted to " + converted);
        return (T) converted;
    }

    /**
     * Converts the value to the given type.
     *
     * @return the converted value, or {@code null} if it cannot be converted.
     */
    private static Object convert(Object value, Class<?> type) {
        if (type == String.class) {
            return value.toString();
        }

        if (!(value instanceof String)) {
            return null;
        }

        final String text = ((String) value).trim();
        try {
            if (type == Boolean.class) {
                if ("true".equalsIgnoreCase(text)) {
                    return Boolean.TRUE;
                }
                if ("false".equalsIgnoreCase(text)) {
                    return Boolean.FALSE;
                }
                return null;
            }
            if (type == Integer.class) {
                return Integer.valueOf(text);
            }
            if (type == Long.class) {
                return Long.valueOf(text);
            }
        } catch (NumberFormatException e) {
            return null;
        }

        return null;
    }
}
