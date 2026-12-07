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

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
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
     * The invalid property values that have already been logged. Many properties are read for every
     * request, so each invalid value is only logged once.
     */
    private static final Set<String> LOGGED_INVALID_VALUES = ConcurrentHashMap.newKeySet();

    /**
     * Search for a property and return a default value if not found. Value
     * returned is of same type as default value.
     *
     * <p>If the default value is not {@code null}, this is the same as
     * {@link #getProperty(Configuration, String, Class, Object)} with the type of the default value.
     * If it is {@code null}, the value is returned unchanged.</p>
     *
     * @param config configuration to search for property.
     * @param name property name.
     * @param defaultValue default value.
     * @param <T> type of default and return value.
     * @return property or default value.
     */
    @SuppressWarnings("unchecked")
    public static <T> T getProperty(Configuration config, String name, T defaultValue) {
        if (defaultValue == null) {
            final Object value = config.getProperty(name);
            LOG.fine(() -> "Property " + name + " is set to " + value);
            return (T) value;
        }

        return getProperty(config, name, (Class<T>) defaultValue.getClass(), defaultValue);
    }

    /**
     * Search for a property of the given type and return a default value if not found.
     *
     * <p>If the property is set to a value of another type, it is converted to the given type
     * where possible: a {@link String} such as {@code "true"}, {@code "42"} or {@code "EXPLICIT"}
     * (as set with an init parameter in {@code web.xml}) to a {@link Boolean}, {@link Integer},
     * {@link Long} or enum constant (by name, ignoring case), and any value to a {@link String}.
     * If that is not possible, a warning is logged once for that value and the default value is
     * returned.</p>
     *
     * @param config configuration to search for property.
     * @param name property name.
     * @param type the type of the property.
     * @param defaultValue default value, may be {@code null}.
     * @param <T> type of the property.
     * @return property or default value.
     */
    public static <T> T getProperty(Configuration config, String name, Class<T> type, T defaultValue) {
        final Object value = config.getProperty(name);

        if (value == null) {
            LOG.fine(() -> "Property " + name + " is not set, using the default value " + defaultValue);
            return defaultValue;
        }

        if (type.isInstance(value)) {
            LOG.fine(() -> "Property " + name + " is set to " + value);
            return type.cast(value);
        }

        final Object converted = convert(value, type);
        if (converted == null) {
            if (LOGGED_INVALID_VALUES.add(name + "=" + value)) {
                LOG.log(Level.WARNING, "Property {0} is set to \"{1}\" ({2}), which cannot be converted to {3}. {4}",
                    new Object[] {name, value, value.getClass().getName(), describe(type),
                        defaultValue != null ? "Using the default value " + defaultValue + " instead." : "Ignoring it."});
            }
            return defaultValue;
        }

        LOG.fine(() -> "Property " + name + " is set to " + value + ", converted to " + converted);
        return type.cast(converted);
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

        if (type.isEnum()) {
            for (Object constant : type.getEnumConstants()) {
                if (((Enum<?>) constant).name().equalsIgnoreCase(text)) {
                    return constant;
                }
            }
        }

        return null;
    }

    private static String describe(Class<?> type) {
        if (type.isEnum()) {
            return type.getName() + " (one of " + Arrays.toString(type.getEnumConstants()) + ")";
        }
        return type.getName();
    }
}
