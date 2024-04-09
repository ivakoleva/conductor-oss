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

import java.io.Serializable;
import java.util.Objects;

import com.netflix.conductor.common.run.TaskSummary;
import com.netflix.conductor.common.run.WorkflowSummary;

/**
 * Represents a workflow execution log that is exported to the Intelligence data processing
 * pipeline.
 */
public class WorkflowExecutionLog implements Serializable {

    private WorkflowSummary workflowSummary;

    private TaskSummary taskSummary;

    public WorkflowExecutionLog() {}

    public WorkflowExecutionLog(final WorkflowSummary workflowSummary) {
        this.workflowSummary = workflowSummary;
    }

    public WorkflowExecutionLog(final TaskSummary taskSummary) {
        this.taskSummary = taskSummary;
    }

    public WorkflowSummary getWorkflowSummary() {
        return workflowSummary;
    }

    public TaskSummary getTaskSummary() {
        return taskSummary;
    }

    public void setWorkflowSummary(WorkflowSummary workflowSummary) {
        this.workflowSummary = workflowSummary;
    }

    public void setTaskSummary(TaskSummary taskSummary) {
        this.taskSummary = taskSummary;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WorkflowExecutionLog that = (WorkflowExecutionLog) o;
        return Objects.equals(workflowSummary, that.workflowSummary)
                && Objects.equals(taskSummary, that.taskSummary);
    }

    @Override
    public int hashCode() {
        return Objects.hash(workflowSummary, taskSummary);
    }
}
