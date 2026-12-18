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
/**
 * Runs Eclipse Krazo on Eclipse Jetty.
 *
 * <p>This artifact contains no code. Add it as a dependency to a web application
 * deployed to the ee11 environment of Jetty 12.1 and it brings Krazo together with
 * Jersey, Weld, Hibernate Validator and JSTL. Jetty provides Servlet, Annotations
 * and the CDI API itself, and Pages and Expression Language with its
 * {@code ee11-apache-jsp} module.</p>
 *
 * <pre>{@code
 * <dependency>
 *     <groupId>org.eclipse.krazo</groupId>
 *     <artifactId>krazo-jetty</artifactId>
 *     <version>...</version>
 * </dependency>
 * }</pre>
 */
package org.eclipse.krazo.jetty;
