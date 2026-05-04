package lab.javelin.server.model;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Duration;
import java.time.Instant;

public class Bot {
    private String id;
    private String os;
    private String javaVersion;
    private String userName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant lastSeen;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", timezone = "UTC")
    private Instant createdAt;

    // Constructors
    public Bot() {}

    public Bot(String id, String os, String javaVersion, String userName) {
        this.id = id;
        this.os = os;
        this.javaVersion = javaVersion;
        this.userName = userName;
        this.createdAt = Instant.now();
        this.lastSeen = Instant.now();
    }

    // Status helper
    public String getStatus() {
        if (lastSeen == null) {
            return "unknown";
        }

        Duration since = Duration.between(lastSeen, Instant.now());
        if (since.toSeconds() < 30) {
            return "online";
        } else if (since.toMinutes() < 5) {
            return "recent";
        } else {
            return "offline";
        }
    }

    public String getLastSeenAgo() {
        if (lastSeen == null) {
            return "never";
        }

        Duration since = Duration.between(lastSeen, Instant.now());
        if (since.toSeconds() < 60) {
            return since.toSeconds() + "s ago";
        } else if (since.toMinutes() < 60) {
            return since.toMinutes() + "m ago";
        } else if (since.toHours() < 24) {
            return since.toHours() + "h ago";
        } else {
            return since.toDays() + "d ago";
        }
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getOs() {
        return os;
    }

    public void setOs(String os) {
        this.os = os;
    }

    public String getJavaVersion() {
        return javaVersion;
    }

    public void setJavaVersion(String javaVersion) {
        this.javaVersion = javaVersion;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Instant getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(Instant lastSeen) {
        this.lastSeen = lastSeen;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}