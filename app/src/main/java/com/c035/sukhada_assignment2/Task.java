package com.c035.sukhada_assignment2;

public class Task {
    private String taskId;
    private String description;
    private String priority;
    private int priorityValue;

    public Task() {}

    public Task(String taskId, String description, String priority) {
        this.taskId = taskId;
        this.description = description;
        this.priority = priority;
        this.priorityValue = getPriorityValue(priority);
    }

    public String getTaskId() { return taskId; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public int getPriorityValue() { return priorityValue; }
    public void setDescription(String description) { this.description = description; }
    public void setPriority(String priority) {
        this.priority = priority;
        this.priorityValue = getPriorityValue(priority);
    }

    int getPriorityValue(String priority) {
        switch (priority) {
            case "High": return 1;
            case "Medium": return 2;
            case "Low": return 3;
            default: return 99;
        }
    }
}
