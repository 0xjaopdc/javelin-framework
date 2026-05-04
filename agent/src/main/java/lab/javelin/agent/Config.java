package lab.javelin.agent;

import java.time.Duration;
import java.util.Random;

public class Config {
    private static final Random random = new Random();

    public String getServerUrl() {
        return System.getenv().getOrDefault("JAVELIN_SERVER_URL", "http://localhost:7878");
    }

    public String getAuthToken() {
        String token = System.getenv("JAVELIN_AUTH_TOKEN");
        if (token == null || token.trim().isEmpty()) {
            throw new RuntimeException("JAVELIN_AUTH_TOKEN environment variable required");
        }
        return token.trim();
    }

    public String getBotId() {
        String hostname = getHostname();
        String user = System.getProperty("user.name", "unknown");
        return hostname + "-" + user;
    }

    public Duration getBeaconInterval() {
        // Base interval + jitter to avoid thundering herd
        int baseSeconds = 5;
        int jitterSeconds = random.nextInt(3); // 0-2 seconds
        return Duration.ofSeconds(baseSeconds + jitterSeconds);
    }

    private String getHostname() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown-host";
        }
    }
}