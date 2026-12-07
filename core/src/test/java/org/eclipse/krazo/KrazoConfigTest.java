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
package org.eclipse.krazo;

import jakarta.mvc.form.FormMethodOverwriter;
import jakarta.mvc.security.Csrf;
import jakarta.ws.rs.core.Configuration;
import org.easymock.EasyMock;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.junit.Assert.assertEquals;

public class KrazoConfigTest {

    @Test
    public void usesDefaultsWhenNotSet() throws Exception {
        assertEquals(Csrf.CsrfOptions.IMPLICIT, config(Csrf.CSRF_PROTECTION, null).getCsrfOptions());
        assertEquals(FormMethodOverwriter.Options.ENABLED,
            config(FormMethodOverwriter.FORM_METHOD_OVERWRITE, null).getFormMethodOverwriteOption());
    }

    @Test
    public void acceptsEnumConstants() throws Exception {
        assertEquals(Csrf.CsrfOptions.EXPLICIT,
            config(Csrf.CSRF_PROTECTION, Csrf.CsrfOptions.EXPLICIT).getCsrfOptions());
        assertEquals(FormMethodOverwriter.Options.DISABLED,
            config(FormMethodOverwriter.FORM_METHOD_OVERWRITE, FormMethodOverwriter.Options.DISABLED)
                .getFormMethodOverwriteOption());
    }

    @Test
    public void acceptsEnumConstantNamesAsStrings() throws Exception {
        assertEquals(Csrf.CsrfOptions.EXPLICIT, config(Csrf.CSRF_PROTECTION, "EXPLICIT").getCsrfOptions());
        assertEquals(Csrf.CsrfOptions.OFF, config(Csrf.CSRF_PROTECTION, " off ").getCsrfOptions());
        assertEquals(FormMethodOverwriter.Options.DISABLED,
            config(FormMethodOverwriter.FORM_METHOD_OVERWRITE, "Disabled").getFormMethodOverwriteOption());
    }

    @Test
    public void warnsOnceAndUsesDefaultForInvalidValues() throws Exception {
        List<LogRecord> records = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                records.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        Logger logger = Logger.getLogger(KrazoConfig.class.getName());
        logger.addHandler(handler);
        try {
            assertEquals(Csrf.CsrfOptions.IMPLICIT, config(Csrf.CSRF_PROTECTION, "no-such-option").getCsrfOptions());
            // read again, as for the next request
            assertEquals(Csrf.CsrfOptions.IMPLICIT, config(Csrf.CSRF_PROTECTION, "no-such-option").getCsrfOptions());
            assertEquals(FormMethodOverwriter.Options.ENABLED,
                config(FormMethodOverwriter.FORM_METHOD_OVERWRITE, 42).getFormMethodOverwriteOption());
        } finally {
            logger.removeHandler(handler);
        }

        assertEquals(2, records.size());
        assertEquals(Level.WARNING, records.get(0).getLevel());
        assertEquals(Csrf.CSRF_PROTECTION, records.get(0).getParameters()[0]);
        assertEquals("no-such-option", records.get(0).getParameters()[1]);
        assertEquals(Level.WARNING, records.get(1).getLevel());
        assertEquals(FormMethodOverwriter.FORM_METHOD_OVERWRITE, records.get(1).getParameters()[0]);
    }

    private static KrazoConfig config(String name, Object value) throws Exception {
        Configuration configuration = EasyMock.createMock(Configuration.class);
        expect(configuration.getProperty(name)).andReturn(value);
        replay(configuration);

        KrazoConfig krazoConfig = new KrazoConfig();
        Field field = KrazoConfig.class.getDeclaredField("config");
        field.setAccessible(true);
        field.set(krazoConfig, configuration);
        return krazoConfig;
    }
}
