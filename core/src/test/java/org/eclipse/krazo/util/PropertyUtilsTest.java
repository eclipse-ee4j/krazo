/*
 * Copyright (c) 2014-2015 Oracle and/or its affiliates. All rights reserved.
 * Copyright (c) 2018, 2019 Eclipse Krazo committers and contributors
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

import org.easymock.EasyMock;
import org.junit.Test;

import jakarta.ws.rs.core.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.easymock.EasyMock.eq;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * The JUnit tests for the PropertyUtils class.
 *
 * @author Florian Hirsch
 */
public class PropertyUtilsTest {

	@Test
	public void getProperty() {
		Configuration config = EasyMock.createStrictMock(Configuration.class);
		expect(config.getProperty(eq("host"))).andReturn("java.net");
		expect(config.getProperty(eq("port"))).andReturn(null);
		replay(config);
		assertEquals("java.net", PropertyUtils.getProperty(config, "host", "oracle.com"));
        assertEquals(8080, (long)PropertyUtils.getProperty(config, "port", 8080));
		verify(config);
	}

    @Test
    public void convertsStringValues() {
        assertEquals(Boolean.TRUE, PropertyUtils.getProperty(config("flag", "true"), "flag", false));
        assertEquals(Boolean.FALSE, PropertyUtils.getProperty(config("flag", " FALSE "), "flag", true));
        assertEquals(Integer.valueOf(42), PropertyUtils.getProperty(config("number", "42"), "number", 0));
        assertEquals(Long.valueOf(42L), PropertyUtils.getProperty(config("number", "42"), "number", 0L));
        assertEquals("42", PropertyUtils.getProperty(config("text", 42), "text", "default"));
    }

    @Test
    public void unchangedWithoutDefaultValue() {
        Object value = new Object();
        assertSame(value, PropertyUtils.getProperty(config("any", value), "any", null));
    }

    @Test
    public void fallsBackToDefaultValueAndWarnsWhenConversionFails() {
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
        Logger logger = Logger.getLogger(PropertyUtils.class.getName());
        logger.addHandler(handler);
        try {
            // previously a ClassCastException in the caller
            boolean flag = PropertyUtils.getProperty(config("flag", "yes"), "flag", false);
            assertFalse(flag);
            assertEquals(Integer.valueOf(8080), PropertyUtils.getProperty(config("port", "http"), "port", 8080));
            assertEquals(Boolean.TRUE, PropertyUtils.getProperty(config("flag", 1), "flag", true));
        } finally {
            logger.removeHandler(handler);
        }

        assertEquals(3, records.size());
        for (LogRecord record : records) {
            assertEquals(Level.WARNING, record.getLevel());
        }
        assertEquals("flag", records.get(0).getParameters()[0]);
        assertEquals("yes", records.get(0).getParameters()[1]);
    }

    @Test
    public void typedLookupConvertsEnumNamesAndChecksType() {
        assertEquals(TimeUnit.SECONDS,
            PropertyUtils.getProperty(config("unit", " seconds "), "unit", TimeUnit.class, TimeUnit.MINUTES));
        assertEquals(TimeUnit.MINUTES,
            PropertyUtils.getProperty(config("unit", "fortnights"), "unit", TimeUnit.class, TimeUnit.MINUTES));
        // a null default value no longer means the value is returned unchecked
        assertNull(PropertyUtils.getProperty(config("unit", new Object()), "unit", TimeUnit.class, null));
        assertEquals("text", PropertyUtils.getProperty(config("text", "text"), "text", String.class, null));
    }

    @Test
    public void warnsOnlyOncePerInvalidValue() {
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
        Logger logger = Logger.getLogger(PropertyUtils.class.getName());
        logger.addHandler(handler);
        try {
            for (int i = 0; i < 3; i++) {
                assertEquals(Integer.valueOf(1), PropertyUtils.getProperty(config("retries", "many"), "retries", 1));
            }
            assertEquals(Integer.valueOf(1), PropertyUtils.getProperty(config("retries", "lots"), "retries", 1));
        } finally {
            logger.removeHandler(handler);
        }

        assertEquals(2, records.size());
        assertEquals("many", records.get(0).getParameters()[1]);
        assertEquals("lots", records.get(1).getParameters()[1]);
    }

    private static Configuration config(String name, Object value) {
        Configuration config = EasyMock.createMock(Configuration.class);
        expect(config.getProperty(eq(name))).andReturn(value);
        replay(config);
        return config;
    }

}
