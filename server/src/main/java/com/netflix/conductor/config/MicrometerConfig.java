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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.env.Environment;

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
@PropertySource("classpath:" + CommonMetricsConstants.PROPERTY_FILE)
public class MicrometerConfig {

    @Autowired private Environment environment;

    @Value("#{'${ALLOWED_TAGS_FOR_METRICS:taskType,includeRetries,status,taskStatus}'.split(',')}")
    private Set<String> allowedTags;

    // simple-task-name is a custom type that is polled by our worker service for which we want to
    // record metrics.
    @Value(
            "#{'${ALLOWED_TASK_TYPES_FOR_METRICS:simple-task-name,SIMPLE,SWITCH,TERMINATE,FORK_JOIN,JOIN}'.split(',')}")
    private Set<String> allowedTaskTypesForMetrics;

    @Value(
            "#{'${ALLOWED_METRICS:_deciderQueue,task_queue_wait,task_execution,task_poll_error,task_poll,task_poll_count,task_queue_depth,task_in_progress,task_timeout,task_response_timeout,task_pending_time,task_update_conflict,task_update_error,workflow_running}'.split(',')}")
    private Set<String> allowedMetrics;

    @PostConstruct
    private void init() {
        // Our common code for configuration of Micrometer depends on APP_NAME environment variable.
        // Setting it here, so it is guaranteed to be available.
        System.setProperty("APP_NAME", APP_NAME);
        getConfiguredModes(environment).stream()
                .map(t -> t.allocateMeterRegistry(environment))
                .forEach(
                        reg -> {
                            configureFilters(reg);
                            MicrometerRegistry registry = new MicrometerRegistry(reg);
                            Spectator.globalRegistry().add(registry);
                        });

        final String level =
                environment.getRequiredProperty(
                        CommonMetricProperties.RESOURCE_LEAK_DETECTION_LEVEL);
        ResourceLeakDetector.setLevel(ResourceLeakDetector.Level.valueOf(level.toUpperCase()));
    }

    private void configureFilters(MeterRegistry reg) {
        reg.config()
                .meterFilter(
                        appendMetricTypeSuffix(CommonMetricsConstants.Configuration.NAME_SEPARATOR))
                .meterFilter(allowTags(allowedTags))
                .meterFilter(
                        MeterFilter.replaceTagValues(
                                "taskType",
                                tagValue -> "OTHER",
                                allowedTaskTypesForMetrics.toArray(String[]::new)));
        allowedMetrics.forEach(
                metric -> reg.config().meterFilter(MeterFilter.acceptNameStartsWith(metric)));
    }

    private List<CommonMetricsMode> getConfiguredModes(final Environment env) {
        final List<String> modes =
                Arrays.asList(
                        env.getRequiredProperty(CommonMetricProperties.APPLICATION_METRICS_MODE)
                                .split(","));
        return modes.stream().map(CommonMetricsMode::resolve).toList();
    }

    private MeterFilter allowTags(Set<String> allowedTagNames) {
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

    // Append the metric type to name to satisfy micrometer naming constraints
    private MeterFilter appendMetricTypeSuffix(String separator) {
        return new MeterFilter() {
            @Override
            public Meter.Id map(Meter.Id id) {
                return id.withName(id.getName() + separator + id.getType().name());
            }
        };
    }
}
