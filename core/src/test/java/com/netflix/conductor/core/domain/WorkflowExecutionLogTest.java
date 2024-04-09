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
package com.netflix.conductor.core.domain;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;

import org.apache.commons.lang3.StringUtils;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringRunner;

import com.netflix.conductor.common.config.TestObjectMapperConfiguration;
import com.netflix.conductor.common.metadata.tasks.Task;
import com.netflix.conductor.common.metadata.workflow.WorkflowTask;
import com.netflix.conductor.common.run.TaskSummary;
import com.netflix.conductor.common.run.WorkflowSummary;
import com.netflix.conductor.core.execution.TestDeciderService;
import com.netflix.conductor.model.WorkflowModel;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.Any;

import static org.junit.Assert.*;

@ContextConfiguration(classes = {TestObjectMapperConfiguration.class})
@RunWith(SpringRunner.class)
public class WorkflowExecutionLogTest {

    @Autowired protected ObjectMapper objectMapper;

    @Test
    public void canSerializeAndDeserializeObjectWithWorkflowSummary() throws IOException {
        InputStream stream = TestDeciderService.class.getResourceAsStream("/completed.json");
        WorkflowModel workflow = objectMapper.readValue(stream, WorkflowModel.class);

        WorkflowSummary workflowSummary = new WorkflowSummary(workflow.toWorkflow());

        WorkflowExecutionLog workflowExecutionLog = new WorkflowExecutionLog(workflowSummary);

        String json = objectMapper.writeValueAsString(workflowExecutionLog);

        assertTrue(
                "Workflow execution log json cannot be null/blank.", StringUtils.isNotBlank(json));

        WorkflowExecutionLog deserialized =
                objectMapper.readValue(json, WorkflowExecutionLog.class);

        assertEquals(
                "Workflow execution log deserialized value must be the same as original object",
                deserialized,
                workflowExecutionLog);
    }

    @Test
    public void canSerializeAndDeserializeObjectWithTaskSummary() throws JsonProcessingException {
        Task task = getTask();
        TaskSummary taskSummary = new TaskSummary(task);
        WorkflowExecutionLog workflowExecutionLog = new WorkflowExecutionLog(taskSummary);

        String json = objectMapper.writeValueAsString(workflowExecutionLog);

        assertTrue(
                "Workflow execution log json cannot be null/blank.", StringUtils.isNotBlank(json));

        WorkflowExecutionLog deserialized =
                objectMapper.readValue(json, WorkflowExecutionLog.class);

        assertNotNull("Workflow execution log deserialized value must not be null", deserialized);
    }

    private Task getTask() {
        Task task = new Task();

        task.setCallbackAfterSeconds(111L);
        task.setCallbackFromWorker(false);
        task.setCorrelationId("correlation_id");
        task.setInputData(new HashMap<>());
        task.setOutputData(new HashMap<>());
        task.setReferenceTaskName("ref_task_name");
        task.setStartDelayInSeconds(1);
        task.setTaskDefName("task_def_name");
        task.setTaskType("dummy_task_type");
        task.setWorkflowInstanceId("workflowInstanceId");
        task.setWorkflowType("workflowType");
        task.setResponseTimeoutSeconds(11L);
        task.setStatus(Task.Status.COMPLETED);
        task.setRetryCount(0);
        task.setPollCount(0);
        task.setTaskId("taskId");
        task.setWorkflowTask(new WorkflowTask());
        task.setDomain("domain");
        task.setInputMessage(Any.getDefaultInstance());
        task.setOutputMessage(Any.getDefaultInstance());
        task.setRateLimitPerFrequency(11);
        task.setRateLimitFrequencyInSeconds(11);
        task.setExternalInputPayloadStoragePath("externalInputPayloadStoragePath");
        task.setExternalOutputPayloadStoragePath("externalOutputPayloadStoragePath");
        task.setWorkflowPriority(0);
        task.setIteration(1);
        task.setExecutionNameSpace("name_space");
        task.setIsolationGroupId("groupId");
        task.setStartTime(12L);
        task.setEndTime(20L);
        task.setScheduledTime(7L);
        task.setRetried(false);
        task.setReasonForIncompletion("");
        task.setWorkerId("");
        task.setSubWorkflowId("");
        task.setSubworkflowChanged(false);

        return task;
    }
}
