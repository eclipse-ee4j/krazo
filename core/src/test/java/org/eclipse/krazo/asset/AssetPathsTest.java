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

import static org.junit.Assert.assertEquals;

import java.util.Optional;

import org.junit.Test;

public class AssetPathsTest {

    private static final String FOLDER = "/WEB-INF/assets/";

    @Test
    public void encodeKeepsSimplePaths() {
        assertEquals("css/style.css", AssetPaths.encode("css/style.css"));
        assertEquals("js/lib/app-1.0_min~x.js", AssetPaths.encode("js/lib/app-1.0_min~x.js"));
    }

    @Test
    public void encodeRemovesLeadingSlashes() {
        assertEquals("css/style.css", AssetPaths.encode("/css/style.css"));
        assertEquals("css/style.css", AssetPaths.encode("//css/style.css"));
    }

    @Test
    public void encodeEncodesReservedAndNonAsciiCharacters() {
        assertEquals("docs/read%20me.txt", AssetPaths.encode("docs/read me.txt"));
        assertEquals("a%3Bb%3Fc%23d%25e%2Bf%26g%27h%22i", AssetPaths.encode("a;b?c#d%e+f&g'h\"i"));
        assertEquals("%C3%A6%C3%B8%C3%A5.png", AssetPaths.encode("æøå.png"));
    }

    @Test
    public void encodedPathsResolveToOriginalPath() {
        for (String path : new String[]{"css/style.css", "docs/read me.txt", "æøå.png", "a;b?c#d%e+f&g'h\"i"}) {
            assertEquals(Optional.of(FOLDER + path), AssetPaths.resolve(AssetPaths.encode(path), FOLDER));
        }
    }

    @Test
    public void normalizeFolder() {
        assertEquals("/static/", AssetPaths.normalizeFolder("static"));
        assertEquals("/static/", AssetPaths.normalizeFolder("/static"));
        assertEquals("/static/", AssetPaths.normalizeFolder("/static/"));
        assertEquals("/WEB-INF/assets/", AssetPaths.normalizeFolder("/WEB-INF/assets/"));
    }

    @Test
    public void resolveRejectsPathsLeavingTheFolder() {
        for (String path : new String[]{
                "../secret.txt", "%2e%2e/secret.txt", "%2E%2E/secret.txt", "..%2fsecret.txt",
                "%2e%2e%2fsecret.txt", "css/../../secret.txt", "css/%2e%2e/%2e%2e/secret.txt",
                "..%5csecret.txt", "./style.css", "%2e/style.css", "css/%00.css", "css/style.css;jsessionid=x"
        }) {
            assertEquals(path, Optional.empty(), AssetPaths.resolve(path, FOLDER));
        }
    }

    @Test
    public void resolveRejectsEmptySegmentsAndMalformedEncoding() {
        for (String path : new String[]{"", "css/", "css//style.css", "/css/style.css", "css/style%2", "css/%zz.css"}) {
            assertEquals(path, Optional.empty(), AssetPaths.resolve(path, FOLDER));
        }
    }

}
