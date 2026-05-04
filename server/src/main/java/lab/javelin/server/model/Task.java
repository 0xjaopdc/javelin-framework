package lab.javelin.server.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public class Task {
    private String id;
    private String botId;
    private String type;
    private JsonNode params;
    private String status; // pending, success, error
    private String output;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant completedAt;

    // Constructors
    public Task() {}

    public Task(String botId, String type, JsonNode params) {
        this.botId = botId;
        this.type = type;
        this.params = params;
        this.status = "pending";
        this.createdAt = Instant.now();
    }

    // Helper methods
    public boolean isCompleted() {
        return "success".equals(status) || "error".equals(status);
    }

    public boolean isError() {
        return "error".equals(status);
    }

    public String getDurationString() {
        if (createdAt == null || completedAt == null) {
            return "-";
        }

        java.time.Duration duration = java.time.Duration.between(createdAt, completedAt);
        if (duration.toSeconds() < 1) {
            return duration.toMillis() + "ms";
        } else if (duration.toMinutes() < 1) {
            return duration.toSeconds() + "s";
        } else {
            return duration.toMinutes() + "m";
        }
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBotId() {
        return botId;
    }

    public void setBotId(String botId) {
        this.botId = botId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public JsonNode getParams() {
        return params;
    }

    public void setParams(JsonNode params) {
        this.params = params;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}