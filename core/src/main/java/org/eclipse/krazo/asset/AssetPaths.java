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

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Maps between asset paths, the URIs of assets and the locations of assets in the application archive.
 * Assets are served at {@code <base path>/<asset path>/<path of the asset in the asset folder>}.
 */
public final class AssetPaths {

    private static final String ALLOWED = "-._~!$()*,=:@";

    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private AssetPaths() {
    }

    /**
     * Encodes the path of an asset for use in a URI: every segment is percent-encoded, leading slashes are
     * removed.
     *
     * @param path the path of the asset, relative to the asset folder.
     * @return the encoded path, without a leading slash.
     */
    public static String encode(String path) {
        int start = 0;
        while (start < path.length() && path.charAt(start) == '/') {
            start++;
        }
        StringBuilder result = new StringBuilder();
        for (byte b : path.substring(start).getBytes(StandardCharsets.UTF_8)) {
            char c = (char) (b & 0xff);
            if (c == '/' || isAllowed(c)) {
                result.append(c);
            } else {
                result.append('%').append(HEX[(b >> 4) & 0x0f]).append(HEX[b & 0x0f]);
            }
        }
        return result.toString();
    }

    /**
     * Normalizes a folder in the archive, so that it starts and ends with a slash.
     *
     * @param folder the folder.
     * @return the normalized folder.
     */
    public static String normalizeFolder(String folder) {
        String result = folder.startsWith("/") ? folder : "/" + folder;
        return result.endsWith("/") ? result : result + "/";
    }

    /**
     * Resolves the encoded request path of an asset, relative to the asset path, to its location in the
     * archive. Paths that are malformed, have empty segments, contain matrix parameters, or contain segments
     * that could leave the asset folder, such as {@code ..}, are not resolved.
     *
     * @param encodedPath the encoded request path below the asset path, without a leading slash.
     * @param folder      the asset folder, normalized with {@link #normalizeFolder(String)}.
     * @return the location of the asset in the archive, or empty if the path is not valid.
     */
    public static Optional<String> resolve(String encodedPath, String folder) {
        if (encodedPath.isEmpty()) {
            return Optional.empty();
        }
        List<String> segments = new ArrayList<>();
        // split before decoding, so that encoded slashes cannot introduce additional segments
        for (String encoded : encodedPath.split("/", -1)) {
            // a raw semicolon starts matrix parameters, such as a session id, which are not part of the path
            if (encoded.indexOf(';') >= 0) {
                return Optional.empty();
            }
            Optional<String> segment = decode(encoded);
            if (segment.isEmpty() || !isValidSegment(segment.get())) {
                return Optional.empty();
            }
            segments.add(segment.get());
        }
        return Optional.of(folder + String.join("/", segments));
    }

    private static boolean isValidSegment(String segment) {
        return !segment.isEmpty()
                && !segment.equals(".")
                && !segment.equals("..")
                && segment.indexOf('/') < 0
                && segment.indexOf('\\') < 0
                && segment.indexOf('\0') < 0;
    }

    private static Optional<String> decode(String segment) {
        if (segment.indexOf('%') < 0) {
            return Optional.of(segment);
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (c == '%') {
                if (i + 2 >= segment.length()) {
                    return Optional.empty();
                }
                int high = Character.digit(segment.charAt(i + 1), 16);
                int low = Character.digit(segment.charAt(i + 2), 16);
                if (high < 0 || low < 0) {
                    return Optional.empty();
                }
                bytes.write((high << 4) | low);
                i += 2;
            } else {
                bytes.writeBytes(String.valueOf(c).getBytes(StandardCharsets.UTF_8));
            }
        }
        return Optional.of(bytes.toString(StandardCharsets.UTF_8));
    }

    private static boolean isAllowed(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || ALLOWED.indexOf(c) >= 0;
    }

}
