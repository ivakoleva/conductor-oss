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

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.aw.dpa.common.errors.config.ApplicationManifestErrorContextSupplier;
import com.aw.dpa.common.errors.config.ErrorContextSupplier;
import com.aw.dpa.common.errors.config.SentryInitializer;
import com.aw.dpa.common.errors.constants.CommonErrorsConstants;
import com.aw.dpa.common.errors.filter.SentryEventFilter;
import com.aw.dpa.common.errors.modifier.GlobalContextSentryEventModifier;
import com.aw.dpa.common.errors.modifier.UIErrorTracingSentryEventModifier;
import com.aw.dpa.common.errors.service.ErrorReportingConfiguration;
import com.aw.dpa.common.errors.service.SentryEventModifier;
import io.sentry.Sentry;
import io.sentry.SentryOptions;
import io.sentry.log4j2.SentryAppender;
import lombok.Data;

import static com.aw.dpa.common.errors.filter.SentryEventFilterFactory.buildExcludedExceptionsFilter;
import static com.aw.dpa.common.errors.filter.SentryEventFilterFactory.buildExcludedLoggersFilter;

/** Initializes Sentry for a Spring application. */
@Data
@Component
public class SentryAppInitializer implements InitializingBean {

    final Logger log = LoggerFactory.getLogger(SentryInitializer.class);

    private Environment environment;

    @Autowired
    public SentryAppInitializer(Environment environment) {
        this.environment = environment;
    }

    /** Initialize the Sentry SDK to capture error events. */
    @Override
    public void afterPropertiesSet() {
        final ErrorReportingConfiguration config = getErrorReportingConfiguration();

        final String sentryDsn;
        try {
            sentryDsn = this.environment.getRequiredProperty("sentry.sentry-dsn");
        } catch (final IllegalArgumentException e) {
            log.debug("Skipping Sentry configuration. DSN not set.");
            return;
        }

        final Level errorReportingLogLevel =
                Level.toLevel(
                        this.environment.getRequiredProperty("sentry.error-reporting-log-level"));

        // Initialize the Sentry SDK.
        final SentryOptions sentryOptions = config.toSentryOptions(sentryDsn);
        sentryOptions.setTag(
                "job_name", this.environment.getRequiredProperty("sentry.tags.job-name"));
        sentryOptions.setTag(
                "aws_account_number",
                this.environment.getRequiredProperty("sentry.tags.aws_account_number"));
        sentryOptions.setTag(
                "environment_type",
                this.environment.getRequiredProperty("sentry.tags.environment_type"));
        sentryOptions.setTag(
                "component_group",
                this.environment.getRequiredProperty("sentry.tags.component_group"));
        sentryOptions.setEnvironment(this.environment.getRequiredProperty("sentry.environment"));
        Sentry.init(sentryOptions);

        final SentryAppender sentryAppender =
                SentryAppender.createAppender(
                        CommonErrorsConstants.SENTRY_APPENDER_NAME,
                        null,
                        errorReportingLogLevel,
                        sentryDsn,
                        false,
                        null,
                        null);

        sentryAppender.start();

        final LoggerContext context = (LoggerContext) LogManager.getContext(false);
        final Configuration configuration = context.getConfiguration();

        configuration.addAppender(sentryAppender);
        configuration
                .getLoggers()
                .values()
                .forEach(loggerConfig -> loggerConfig.addAppender(sentryAppender, null, null));
        configuration.getRootLogger().addAppender(sentryAppender, null, null);
        context.updateLoggers();
    }

    /**
     * Build and return configuration for error reporting (Sentry).
     *
     * @return The {@link ErrorReportingConfiguration}.
     */
    private ErrorReportingConfiguration getErrorReportingConfiguration() {
        final ErrorContextSupplier errorContextSupplier =
                new ApplicationManifestErrorContextSupplier();

        final Double tracesSampleRate =
                this.environment.getProperty("sentry.traces-sample-rate", Double.class);

        return ErrorReportingConfiguration.builder()
                .release(errorContextSupplier.getRelease())
                .sentryEventFilters(getSentryEventFilters())
                .sentryEventModifiers(getSentryEventModifiers(errorContextSupplier))
                .sentryTracesSampleRate(tracesSampleRate)
                .build();
    }

    private List<SentryEventFilter> getSentryEventFilters() {
        final String[] excludedLoggerNames =
                this.environment.getProperty(
                        "sentry.error-reporting-logger-excludes", String[].class);
        final Set<String> excludedLoggerNamesSet =
                excludedLoggerNames == null
                        ? Set.of()
                        : Arrays.stream(excludedLoggerNames).collect(Collectors.toSet());
        return Arrays.asList(
                buildExcludedLoggersFilter(excludedLoggerNamesSet),
                buildExcludedExceptionsFilter());
    }

    private List<SentryEventModifier> getSentryEventModifiers(
            final ErrorContextSupplier errorContextSupplier) {
        return Arrays.asList(
                new GlobalContextSentryEventModifier(errorContextSupplier),
                new UIErrorTracingSentryEventModifier());
    }
}
