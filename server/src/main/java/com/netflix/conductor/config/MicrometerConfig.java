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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;

import com.netflix.spectator.api.Registry;
import com.netflix.spectator.api.Spectator;
import com.netflix.spectator.micrometer.MicrometerRegistry;

import com.aw.dpa.common.metrics.config.CommonMetricsMode;
import com.aw.dpa.common.metrics.constants.CommonMetricProperties;
import com.aw.dpa.common.metrics.constants.CommonMetricsConstants;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.shaded.io.netty.util.ResourceLeakDetector;
import jakarta.annotation.PostConstruct;

import static com.netflix.conductor.Conductor.APP_NAME;

@Configuration
@ConditionalOnProperty(
        value = "APPLICATION_METRICS_DISABLED",
        havingValue = "false",
        matchIfMissing = true)
@PropertySource("classpath:" + CommonMetricsConstants.PROPERTY_FILE)
public class MicrometerConfig {

    private final Environment env;

    public MicrometerConfig(final Environment environment) {
        // Our common code for configuration of Micrometer depends on APP_NAME environment variable.
        // Setting it here, so it is guaranteed to be available.
        System.setProperty("APP_NAME", APP_NAME);
        this.env = environment;
    }

    @Bean
    @ConditionalOnExpression("#{'${APPLICATION_METRICS_MODE}'.contains('CLOUDWATCH')}")
    public MeterRegistry cloudwatchMeterRegistry(final Environment environment) {
        return CommonMetricsMode.resolve("CLOUDWATCH").allocateMeterRegistry(environment);
    }

    @Bean
    @ConditionalOnExpression("#{'${APPLICATION_METRICS_MODE}'.contains('SIMPLE')}")
    public MeterRegistry simpleMeterRegistry(final Environment environment) {
        return CommonMetricsMode.resolve("SIMPLE").allocateMeterRegistry(environment);
    }

    @Bean
    @ConditionalOnExpression("#{'${APPLICATION_METRICS_MODE}'.contains('STATSD')}")
    public MeterRegistry statsdMeterRegistry(final Environment environment) {
        return CommonMetricsMode.resolve("STATSD").allocateMeterRegistry(environment);
    }

    @Bean
    @ConditionalOnExpression("#{'${APPLICATION_METRICS_MODE}'.contains('JMX')}")
    public MeterRegistry jmxMeterRegistry(final Environment environment) {
        return CommonMetricsMode.resolve("JMX").allocateMeterRegistry(environment);
    }

    @Bean
    public MeterFilter allowTags(final MicrometerProperties micrometerProperties) {
        final Set<String> allowedTagNames = micrometerProperties.getAllowedTags();
        return new MeterFilter() {
            @Override
            public Meter.Id map(Meter.Id id) {
                List<Tag> tags = new ArrayList<>();
                for (Tag tag : id.getTags()) {
                    if (CommonMetricsConstants.TagName.SYSTEM_NAME.equals(tag.getKey())
                            || (Objects.nonNull(allowedTagNames)
                                    && allowedTagNames.contains(tag.getKey()))) {
                        tags.add(tag);
                    }
                }

                return id.replaceTags(tags);
            }
        };
    }

    @Bean
    public MeterFilter reduceTaskTypeTag(MicrometerProperties micrometerProperties) {
        return MeterFilter.replaceTagValues(
                "taskType",
                tagValue -> "SYSTEM",
                micrometerProperties.getAllowedTaskTypesForMetrics().toArray(String[]::new));
    }

    // Append the metric type to name to satisfy micrometer naming constraints
    @Bean
    public MeterFilter appendMetricTypeSuffix() {
        return new MeterFilter() {
            @Override
            public Meter.Id map(Meter.Id id) {
                return id.withName(
                        id.getName()
                                + CommonMetricsConstants.Configuration.NAME_SEPARATOR
                                + id.getType().name());
            }
        };
    }

    @Bean
    public MeterFilter denyNotAllowedMetrics(MicrometerProperties micrometerProperties) {
        return MeterFilter.denyUnless(
                (id) -> isMeterNameAllowed(id, micrometerProperties.getAllowedMetrics()));
    }

    private boolean isMeterNameAllowed(Meter.Id id, final Set<String> allowedMetrics) {
        String prefix = APP_NAME + CommonMetricsConstants.Configuration.NAME_SEPARATOR;
        return allowedMetrics.stream()
                .anyMatch(allowedMetric -> id.getName().startsWith(prefix + allowedMetric));
    }

    @Bean
    public Registry registry(List<MeterRegistry> micrometerRegistries) {
        micrometerRegistries.forEach(
                reg -> {
                    MicrometerRegistry registry = new MicrometerRegistry(reg);
                    Spectator.globalRegistry().add(registry);
                });
        return Spectator.globalRegistry();
    }

    @PostConstruct
    public void init() {
        final String level =
                this.env.getRequiredProperty(CommonMetricProperties.RESOURCE_LEAK_DETECTION_LEVEL);
        ResourceLeakDetector.setLevel(ResourceLeakDetector.Level.valueOf(level.toUpperCase()));
    }
}
