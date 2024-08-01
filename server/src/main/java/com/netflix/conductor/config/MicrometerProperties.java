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

import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import lombok.Getter;

@Component
@Getter
public class MicrometerProperties {

    @Value("#{'${ALLOWED_TAGS_FOR_METRICS:taskType,status,taskStatus,includeRetries}'.split(',')}")
    private Set<String> allowedTags;

    // simple-task-name is a custom type that is polled by our worker service for which we want to
    // record metrics.
    @Value("#{'${ALLOWED_TASK_TYPES_FOR_METRICS:simple-task-name}'.split(',')}")
    private Set<String> allowedTaskTypesForMetrics;

    @Value(
            "#{'${ALLOWED_METRICS:_deciderQueue,task_queue_wait,task_execution,task_poll_error,task_poll,task_poll_count,task_timeout,task_response_timeout,task_pending_time,task_update_conflict,task_update_error}'.split(',')}")
    private Set<String> allowedMetrics;

    @Value("#{'${APPLICATION_METRICS_MODE}'.split(',')}")
    private Set<String> configuredMetricModes;
}
