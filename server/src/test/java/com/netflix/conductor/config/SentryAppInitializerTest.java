/*
 * Copyright 2024 Conductor Authors.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 */
package com.netflix.conductor.config;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.env.MockEnvironment;

import static com.aw.dpa.common.errors.constants.CommonErrorsConstants.SENTRY_APPENDER_NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SentryAppInitializerTest {

    private SentryAppInitializer appInitializer;

    private MockEnvironment mockEnvironment;

    private LoggerContext context;

    @Before
    public void setup() {
        this.mockEnvironment =
                new MockEnvironment()
                        .withProperty("sentry.traces-sample-rate", "0.0")
                        .withProperty(
                                "sentry.sentry-dsn", "https://12345678@fake-sentry.io/12345678")
                        .withProperty("sentry.error-reporting-logger-excludes", "")
                        .withProperty("sentry.error-reporting-log-level", "WARN")
                        .withProperty("sentry.tags.job-name", "Conductor")
                        .withProperty("sentry.tags.aws_account_number", "00000000")
                        .withProperty("sentry.tags.environment_type", "localdev")
                        .withProperty("sentry.tags.component_group", "Workflows")
                        .withProperty("sentry.environment", "localdev");

        this.appInitializer = new SentryAppInitializer(this.mockEnvironment);

        this.context = (LoggerContext) LogManager.getContext(false);
        this.context
                .getConfiguration()
                .getLoggers()
                .values()
                .forEach(loggerConfig -> loggerConfig.removeAppender(SENTRY_APPENDER_NAME));
    }

    @Test
    public void canInitializeSentry() {
        // Verify that all loggers have 1 appender and that its not the sentry appender
        final Configuration configuration = this.context.getConfiguration();
        final int startingLoggerCount = configuration.getLoggers().size();

        assertSentryAppenderNotPresent();

        this.appInitializer.afterPropertiesSet();

        // Number of loggers should remain unchanged
        assertEquals(this.context.getConfiguration().getLoggers().size(), startingLoggerCount);

        // All the loggers should have the sentry appender attached
        assertSentryAppenderPresent();
    }

    @Test(expected = IllegalStateException.class)
    public void cannotInitializeSentryWithPropertiesMissing() {
        this.mockEnvironment = new MockEnvironment();
        this.appInitializer = new SentryAppInitializer(this.mockEnvironment);

        this.appInitializer.afterPropertiesSet();
    }

    @Test
    public void cannotInitializeSentryWhenSentryDSNUnresolved() {
        this.mockEnvironment.setProperty("sentry.sentry-dsn", "${SENTRY_DSN}");
        this.appInitializer = new SentryAppInitializer(this.mockEnvironment);

        assertSentryAppenderNotPresent();

        this.appInitializer.afterPropertiesSet();

        assertSentryAppenderNotPresent();
    }

    private void assertSentryAppenderNotPresent() {
        assertTrue(
                this.context.getConfiguration().getLoggers().values().stream()
                        .noneMatch(
                                logger -> logger.getAppenders().containsKey(SENTRY_APPENDER_NAME)));
    }

    private void assertSentryAppenderPresent() {
        assertTrue(
                this.context.getConfiguration().getLoggers().values().stream()
                        .allMatch(
                                logger -> logger.getAppenders().containsKey(SENTRY_APPENDER_NAME)));
    }
}
