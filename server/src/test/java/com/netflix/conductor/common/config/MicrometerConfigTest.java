/*
 * Copyright 2021 Conductor Authors.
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
package com.netflix.conductor.common.config;

import java.util.List;
import java.util.Optional;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit4.SpringRunner;

import com.netflix.conductor.metrics.Monitors;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@RunWith(SpringRunner.class)
@TestPropertySource(value = "classpath:application-test.properties")
public class MicrometerConfigTest {

    @Autowired private List<MeterRegistry> meterRegistryList;

    @Test
    public void testDoesNotRecordNotAllowedMetric() {
        Monitors.recordWorkflowStartSuccess("wfType", "1", "conductor");
        final MeterRegistry meterRegistry = this.meterRegistryList.get(0);
        final Optional<Meter.Id> shouldNotExist =
                meterRegistry.getMeters().stream()
                        .map(Meter::getId)
                        .filter(id -> id.getName().startsWith("conductor.workflow_start_success"))
                        .findAny();
        assertTrue(shouldNotExist.isEmpty());
    }

    @Test
    public void testRecordsAllowedMetric() {
        Monitors.recordTaskPoll("simple-task-type");
        final MeterRegistry meterRegistry = this.meterRegistryList.get(0);
        final Optional<Meter.Id> shouldExist =
                meterRegistry.getMeters().stream()
                        .map(Meter::getId)
                        .filter(id -> id.getName().startsWith("conductor.task_poll"))
                        .findAny();
        assertTrue(shouldExist.isPresent());
    }

    @Test
    public void testDoesNotRecordNotAllowedTags() {
        Monitors.recordQueueDepth("simple-task-name", 1, "conductor");
        final MeterRegistry meterRegistry = this.meterRegistryList.get(0);
        meterRegistry.getMeters().stream()
                .flatMap(meter -> meter.getId().getTags().stream())
                .forEach(
                        tag -> {
                            assertNotEquals("ownerApp", tag.getKey());
                        });
    }

    @Test
    public void testDoesNotRecordNotAllowedTaskTypes() {
        Monitors.recordQueueDepth("HUMAN", 1, "conductor");
        final MeterRegistry meterRegistry = this.meterRegistryList.get(0);
        meterRegistry.getMeters().stream()
                .flatMap(meter -> meter.getId().getTags().stream())
                .forEach(
                        tag -> {
                            // Prevent conflict between tests as the metric registry is shared.
                            if (tag.getKey().equals("taskType")
                                    && !tag.getValue().equals("simple-task-name")) {
                                assertEquals("SYSTEM", tag.getValue());
                            }
                            assertNotEquals("ownerApp", tag.getKey());
                        });
    }
}
