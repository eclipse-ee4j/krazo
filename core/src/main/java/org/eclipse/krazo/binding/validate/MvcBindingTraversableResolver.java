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
package org.eclipse.krazo.binding.validate;

import jakarta.mvc.binding.MvcBinding;
import jakarta.validation.Path;
import jakarta.validation.TraversableResolver;
import jakarta.validation.Validation;
import org.eclipse.krazo.util.ControllerUtils;

import java.lang.annotation.ElementType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <p>A {@link TraversableResolver} that hides properties annotated with {@link MvcBinding} on controller
 * instances. Krazo validates those properties itself and reports violations through
 * {@link jakarta.mvc.binding.BindingResult}. Validators built from a factory configured with this resolver,
 * such as the one the Jakarta REST implementation uses to validate resources, skip them, so invalid input does
 * not make the request fail before the controller is invoked.</p>
 *
 * <p>This is only needed where Krazo cannot keep the Jakarta REST implementation from validating controllers,
 * for instance on Open Liberty. Configure it in {@code META-INF/validation.xml}:</p>
 *
 * <pre>{@code
 * <validation-config ...>
 *     <traversable-resolver>org.eclipse.krazo.binding.validate.MvcBindingTraversableResolver</traversable-resolver>
 * </validation-config>
 * }</pre>
 *
 * <p>All other properties, and all decisions about cascading, are delegated to the default traversable resolver
 * of the Bean Validation provider.</p>
 */
public class MvcBindingTraversableResolver implements TraversableResolver {

    private final Map<Class<?>, Boolean> controllers = new ConcurrentHashMap<>();

    private volatile TraversableResolver delegate;

    /**
     * Creates a resolver delegating to the default traversable resolver of the default Bean Validation provider.
     */
    public MvcBindingTraversableResolver() {
    }

    /**
     * Creates a resolver delegating to the given traversable resolver.
     *
     * @param delegate the resolver to delegate to, must not be {@code null}.
     */
    public MvcBindingTraversableResolver(TraversableResolver delegate) {
        if (delegate == null) {
            throw new NullPointerException("delegate must not be null");
        }
        this.delegate = delegate;
    }

    /**
     * Returns the resolver this resolver delegates to. Krazo validates controllers with it, so that the
     * properties hidden by this resolver are validated by Krazo.
     *
     * @return the delegate, never {@code null}.
     */
    public TraversableResolver getDelegate() {
        TraversableResolver result = delegate;
        if (result == null) {
            result = Validation.byDefaultProvider().configure().getDefaultTraversableResolver();
            delegate = result;
        }
        return result;
    }

    @Override
    public boolean isReachable(Object traversableObject, Path.Node traversableProperty, Class<?> rootBeanType,
                               Path pathToTraversableObject, ElementType elementType) {
        if (isMvcBindingOfController(traversableObject, traversableProperty, elementType)) {
            return false;
        }
        return getDelegate().isReachable(traversableObject, traversableProperty, rootBeanType,
                pathToTraversableObject, elementType);
    }

    @Override
    public boolean isCascadable(Object traversableObject, Path.Node traversableProperty, Class<?> rootBeanType,
                                Path pathToTraversableObject, ElementType elementType) {
        return getDelegate().isCascadable(traversableObject, traversableProperty, rootBeanType,
                pathToTraversableObject, elementType);
    }

    private boolean isMvcBindingOfController(Object object, Path.Node property, ElementType elementType) {
        if (object == null || property == null || property.getName() == null) {
            return false;
        }
        Class<?> type = object.getClass();
        if (!controllers.computeIfAbsent(type, ControllerUtils::isController)) {
            return false;
        }
        String name = property.getName();
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            if (elementType == ElementType.FIELD) {
                Field field = declaredField(c, name);
                if (field != null) {
                    return field.isAnnotationPresent(MvcBinding.class);
                }
            } else if (elementType == ElementType.METHOD) {
                Method getter = declaredGetter(c, name);
                if (getter != null && getter.isAnnotationPresent(MvcBinding.class)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Field declaredField(Class<?> type, String name) {
        try {
            return type.getDeclaredField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private static Method declaredGetter(Class<?> type, String property) {
        String suffix = Character.toUpperCase(property.charAt(0)) + property.substring(1);
        for (String prefix : new String[]{"get", "is"}) {
            try {
                return type.getDeclaredMethod(prefix + suffix);
            } catch (NoSuchMethodException e) {
                // try the next prefix
            }
        }
        return null;
    }

}
