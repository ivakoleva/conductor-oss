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

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit4.SpringRunner;

import com.netflix.conductor.metrics.Monitors;
import com.netflix.spectator.api.CompositeRegistry;
import com.netflix.spectator.api.Spectator;
import com.netflix.spectator.micrometer.MicrometerRegistry;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;

import static org.junit.Assert.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@RunWith(SpringRunner.class)
@TestPropertySource(value = "classpath:application-test.properties")
public class MicrometerConfigTest {

    @Test
    public void testDoesNotRecordNotAllowedMetric()
            throws NoSuchMethodException,
                    InvocationTargetException,
                    IllegalAccessException,
                    NoSuchFieldException {
        Monitors.recordWorkflowStartSuccess("wfType", "1", "conductor");
        final MeterRegistry meterRegistry = getMeterRegistry();
        final Optional<Meter.Id> shouldNotExist =
                meterRegistry.getMeters().stream()
                        .map(Meter::getId)
                        .filter(id -> id.getName().startsWith("conductor.workflow_start_success"))
                        .findAny();
        assertTrue(shouldNotExist.isEmpty());
    }

    @Test
    public void testRecordsAllowedMetric()
            throws NoSuchMethodException,
                    InvocationTargetException,
                    IllegalAccessException,
                    NoSuchFieldException {
        Monitors.recordTaskPoll("simple-task-type");
        final MeterRegistry meterRegistry = getMeterRegistry();
        final Optional<Meter.Id> shouldExist =
                meterRegistry.getMeters().stream()
                        .map(Meter::getId)
                        .filter(id -> id.getName().startsWith("conductor.task_poll"))
                        .findAny();
        assertTrue(shouldExist.isPresent());
    }

    @Test
    public void testDoesNotRecordNotAllowedTags()
            throws NoSuchMethodException,
                    InvocationTargetException,
                    IllegalAccessException,
                    NoSuchFieldException {
        Monitors.recordQueueDepth("simple-task-name", 1, "conductor");
        final MeterRegistry meterRegistry = getMeterRegistry();
        meterRegistry.getMeters().stream()
                .flatMap(meter -> meter.getId().getTags().stream())
                .forEach(
                        tag -> {
                            assertNotEquals("ownerApp", tag.getKey());
                        });
    }

    @Test
    public void testDoesNotRecordNotAllowedTaskTypes()
            throws NoSuchMethodException,
                    InvocationTargetException,
                    IllegalAccessException,
                    NoSuchFieldException {
        Monitors.recordQueueDepth("HUMAN", 1, "conductor");
        final MeterRegistry meterRegistry = getMeterRegistry();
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

    private static MeterRegistry getMeterRegistry()
            throws NoSuchMethodException,
                    IllegalAccessException,
                    InvocationTargetException,
                    NoSuchFieldException {
        final Method findMethod = CompositeRegistry.class.getDeclaredMethod("find", Class.class);
        findMethod.setAccessible(true);
        final MicrometerRegistry micrometerRegistry =
                (MicrometerRegistry)
                        findMethod.invoke(Spectator.globalRegistry(), MicrometerRegistry.class);
        final Field field = MicrometerRegistry.class.getDeclaredField("impl");
        field.setAccessible(true);
        return (MeterRegistry) field.get(micrometerRegistry);
    }
}
