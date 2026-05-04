package lab.javelin.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 🔒 Enhanced Configuration Management for Javelin Agent
 *
 * This enhanced configuration system provides:
 * - Multi-source configuration (env vars, config files, defaults)
 * - Comprehensive validation with detailed error messages
 * - Secure defaults and educational safeguards
 * - Environment-specific profiles (lab, dev, research)
 * - Configuration audit logging
 *
 * Educational Value:
 * - Demonstrates secure configuration practices
 * - Shows input validation techniques
 * - Illustrates defense-in-depth for configuration security
 */
public class EnhancedConfig {
    private static final Logger logger = LoggerFactory.getLogger(EnhancedConfig.class);
    private static final Logger auditLogger = LoggerFactory.getLogger("lab.javelin.audit");

    // 🔒 Security: Secure defaults
    private static final String DEFAULT_SERVER_URL = "https://localhost:7878";
    private static final int DEFAULT_BEACON_INTERVAL = 5000; // 5 seconds
    private static final int DEFAULT_JITTER_RANGE = 2000;    // 0-2 seconds
    private static final int DEFAULT_REQUEST_TIMEOUT = 30000; // 30 seconds
    private static final int DEFAULT_MAX_RETRIES = 3;

    // 🎓 Educational: Configuration validation patterns
    private static final Pattern TOKEN_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{8,128}$");
    private static final Pattern HOSTNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9.-]+$");

    // Configuration values
    private final String serverUrl;
    private final String authToken;
    private final String botId;
    private final int beaconInterval;
    private final int jitterRange;
    private final int requestTimeout;
    private final int maxRetries;
    private final boolean labMode;
    private final String environment;
    private final Map<String, String> customProperties;

    // 🏗️ Builder Pattern for Complex Configuration
    public static class Builder {
        private String serverUrl;
        private String authToken;
        private String botId;
        private int beaconInterval = DEFAULT_BEACON_INTERVAL;
        private int jitterRange = DEFAULT_JITTER_RANGE;
        private int requestTimeout = DEFAULT_REQUEST_TIMEOUT;
        private int maxRetries = DEFAULT_MAX_RETRIES;
        private boolean labMode = false;
        private String environment = "lab";
        private Map<String, String> customProperties = new HashMap<>();

        public Builder serverUrl(String serverUrl) {
            this.serverUrl = serverUrl;
            return this;
        }

        public Builder authToken(String authToken) {
            this.authToken = authToken;
            return this;
        }

        public Builder botId(String botId) {
            this.botId = botId;
            return this;
        }

        public Builder beaconInterval(int beaconInterval) {
            this.beaconInterval = beaconInterval;
            return this;
        }

        public Builder labMode(boolean labMode) {
            this.labMode = labMode;
            return this;
        }

        public Builder environment(String environment) {
            this.environment = environment;
            return this;
        }

        public EnhancedConfig build() throws ConfigurationException {
            return new EnhancedConfig(this);
        }
    }

    private EnhancedConfig(Builder builder) throws ConfigurationException {
        // 🔒 Security: Validate all inputs
        this.serverUrl = validateAndNormalizeServerUrl(builder.serverUrl);
        this.authToken = validateAuthToken(builder.authToken);
        this.botId = generateBotId(builder.botId);
        this.beaconInterval = validateBeaconInterval(builder.beaconInterval);
        this.jitterRange = validateJitterRange(builder.jitterRange);
        this.requestTimeout = validateTimeout(builder.requestTimeout);
        this.maxRetries = validateMaxRetries(builder.maxRetries);
        this.labMode = builder.labMode;
        this.environment = validateEnvironment(builder.environment);
        this.customProperties = Map.copyOf(builder.customProperties);

        // 🎓 Educational: Log configuration creation for audit
        auditConfigurationCreation();
    }

    /**
     * 🔄 Factory method: Load configuration from multiple sources with precedence
     * 1. Command line arguments (highest precedence)
     * 2. Environment variables
     * 3. Configuration file
     * 4. Secure defaults (lowest precedence)
     */
    public static EnhancedConfig load() throws ConfigurationException {
        logger.info("Loading enhanced configuration from multiple sources...");

        Builder builder = new Builder();

        // 1. Load from configuration file (if exists)
        loadFromConfigFile(builder);

        // 2. Load from environment variables
        loadFromEnvironment(builder);

        // 3. Apply educational safeguards
        enforceEducationalSafeguards(builder);

        return builder.build();
    }

    /**
     * 🔧 Load configuration from YAML/JSON file
     */
    private static void loadFromConfigFile(Builder builder) {
        String configFile = System.getProperty("javelin.config.file", "javelin-agent.json");
        Path configPath = Paths.get(configFile);

        if (Files.exists(configPath)) {
            try {
                logger.info("Loading configuration from file: {}", configPath);
                String content = Files.readString(configPath);
                ObjectMapper mapper = new ObjectMapper();
                JsonNode config = mapper.readTree(content);

                // Load values from config file
                if (config.has("serverUrl")) {
                    builder.serverUrl(config.get("serverUrl").asText());
                }
                if (config.has("authToken")) {
                    builder.authToken(config.get("authToken").asText());
                }
                if (config.has("beaconInterval")) {
                    builder.beaconInterval(config.get("beaconInterval").asInt());
                }
                if (config.has("environment")) {
                    builder.environment(config.get("environment").asText());
                }

                logger.info("Configuration loaded from file successfully");

            } catch (IOException e) {
                logger.warn("Failed to load configuration file: {}", e.getMessage());
            }
        } else {
            logger.debug("No configuration file found at: {}", configPath);
        }
    }

    /**
     * 🌍 Load configuration from environment variables
     */
    private static void loadFromEnvironment(Builder builder) {
        Map<String, String> env = System.getenv();

        // Server URL with validation
        Optional.ofNullable(env.get("JAVELIN_SERVER_URL"))
                .ifPresent(builder::serverUrl);

        // Authentication token
        Optional.ofNullable(env.get("JAVELIN_AUTH_TOKEN"))
                .ifPresent(builder::authToken);

        // Bot ID override
        Optional.ofNullable(env.get("JAVELIN_BOT_ID"))
                .ifPresent(builder::botId);

        // Beacon interval
        Optional.ofNullable(env.get("JAVELIN_BEACON_INTERVAL"))
                .map(Integer::parseInt)
                .ifPresent(builder::beaconInterval);

        // Environment
        Optional.ofNullable(env.get("JAVELIN_ENVIRONMENT"))
                .ifPresent(builder::environment);

        logger.debug("Environment variables loaded");
    }

    /**
     * 🎓 Enforce educational safeguards
     */
    private static void enforceEducationalSafeguards(Builder builder) throws ConfigurationException {
        // Educational Lab Mode Check
        String labAck = System.getenv("JAVELIN_LAB_ACK");
        if (!"1".equals(labAck)) {
            throw new ConfigurationException(
                "🎓 EDUCATIONAL SAFEGUARD: JAVELIN_LAB_ACK=1 required for agent execution.\n" +
                "This acknowledges the educational purpose and controlled lab environment.\n" +
                "See: https://github.com/your-repo/javelin for educational guidelines"
            );
        }
        builder.labMode(true);

        // Validate environment is educational
        if (!isEducationalEnvironment(builder.environment)) {
            throw new ConfigurationException(
                "Invalid environment: " + builder.environment +
                ". Allowed educational environments: lab, dev, research, classroom"
            );
        }

        logger.info("✅ Educational safeguards validated successfully");
    }

    /**
     * 🔒 Validate and normalize server URL
     */
    private String validateAndNormalizeServerUrl(String url) throws ConfigurationException {
        if (url == null || url.trim().isEmpty()) {
            url = DEFAULT_SERVER_URL;
        }

        try {
            URI uri = new URI(url);

            // Security validation
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equals("http") && !scheme.equals("https"))) {
                throw new ConfigurationException("Invalid URL scheme. Only HTTP/HTTPS allowed: " + url);
            }

            String host = uri.getHost();
            if (host == null || !HOSTNAME_PATTERN.matcher(host).matches()) {
                throw new ConfigurationException("Invalid hostname in URL: " + url);
            }

            int port = uri.getPort();
            if (port != -1 && (port < 1 || port > 65535)) {
                throw new ConfigurationException("Invalid port in URL: " + port);
            }

            // Educational warning for HTTP
            if ("http".equals(scheme)) {
                logger.warn("🔒 SECURITY WARNING: Using unencrypted HTTP connection to C2 server");
                logger.warn("Educational note: This demonstrates insecure C2 communication");
            }

            return uri.toString();

        } catch (URISyntaxException e) {
            throw new ConfigurationException("Invalid server URL format: " + url, e);
        }
    }

    /**
     * 🔐 Validate authentication token
     */
    private String validateAuthToken(String token) throws ConfigurationException {
        if (token == null || token.trim().isEmpty()) {
            throw new ConfigurationException(
                "Authentication token is required. Set JAVELIN_AUTH_TOKEN environment variable.\n" +
                "Educational note: This demonstrates the importance of authentication in C2 frameworks."
            );
        }

        // Security validation
        if (!TOKEN_PATTERN.matcher(token).matches()) {
            throw new ConfigurationException(
                "Invalid authentication token format. Must be 8-128 alphanumeric characters.\n" +
                "Educational note: Proper token format helps prevent injection attacks."
            );
        }

        // Educational warning for weak tokens
        if (token.length() < 16) {
            logger.warn("🔒 SECURITY WARNING: Authentication token is short ({}). Use 16+ characters.", token.length());
        }

        if (token.equals("demo-token") || token.equals("test-token") || token.equals("password")) {
            logger.warn("🔒 SECURITY WARNING: Using default/weak authentication token");
            logger.warn("Educational note: This demonstrates weak credential vulnerabilities");
        }

        return token;
    }

    /**
     * 🤖 Generate or validate bot ID
     */
    private String generateBotId(String providedId) {
        if (providedId != null && !providedId.trim().isEmpty()) {
            // Validate provided ID
            if (providedId.length() > 100) {
                logger.warn("Bot ID truncated to 100 characters");
                return providedId.substring(0, 100);
            }
            return providedId;
        }

        // Generate default bot ID
        try {
            String hostname = java.net.InetAddress.getLocalHost().getHostName();
            String username = System.getProperty("user.name", "unknown");
            String javaVersion = System.getProperty("java.version", "unknown");

            return String.format("%s-%s-java%s",
                sanitizeId(hostname),
                sanitizeId(username),
                sanitizeId(javaVersion.split("\\.")[0]) // Major version only
            );
        } catch (Exception e) {
            logger.warn("Failed to generate bot ID: {}", e.getMessage());
            return "unknown-agent-" + System.currentTimeMillis();
        }
    }

    private String sanitizeId(String input) {
        return input.replaceAll("[^a-zA-Z0-9-]", "").toLowerCase();
    }

    /**
     * ⏱️ Validate beacon interval
     */
    private int validateBeaconInterval(int interval) throws ConfigurationException {
        if (interval < 1000) {
            throw new ConfigurationException(
                "Beacon interval too short: " + interval + "ms. Minimum: 1000ms.\n" +
                "Educational note: Rapid beaconing increases detection risk."
            );
        }

        if (interval > 300000) { // 5 minutes
            logger.warn("Long beacon interval ({}ms) may impact educational demonstrations", interval);
        }

        return interval;
    }

    private int validateJitterRange(int jitter) throws ConfigurationException {
        if (jitter < 0) {
            throw new ConfigurationException("Jitter range cannot be negative: " + jitter);
        }

        if (jitter > beaconInterval) {
            throw new ConfigurationException(
                "Jitter range (" + jitter + "ms) cannot exceed beacon interval (" + beaconInterval + "ms)"
            );
        }

        return jitter;
    }

    private int validateTimeout(int timeout) throws ConfigurationException {
        if (timeout < 5000) {
            throw new ConfigurationException("Request timeout too short: " + timeout + "ms. Minimum: 5000ms");
        }
        return timeout;
    }

    private int validateMaxRetries(int retries) throws ConfigurationException {
        if (retries < 0 || retries > 10) {
            throw new ConfigurationException("Max retries must be between 0 and 10: " + retries);
        }
        return retries;
    }

    private String validateEnvironment(String env) throws ConfigurationException {
        if (!isEducationalEnvironment(env)) {
            throw new ConfigurationException("Invalid environment: " + env);
        }
        return env;
    }

    private static boolean isEducationalEnvironment(String env) {
        return env != null && (
            env.equals("lab") ||
            env.equals("dev") ||
            env.equals("research") ||
            env.equals("classroom") ||
            env.equals("demo")
        );
    }

    /**
     * 📝 Audit configuration creation
     */
    private void auditConfigurationCreation() {
        Map<String, Object> auditData = Map.of(
            "event", "configuration_loaded",
            "serverUrl", maskUrl(serverUrl),
            "environment", environment,
            "labMode", labMode,
            "beaconInterval", beaconInterval,
            "botId", botId,
            "timestamp", java.time.Instant.now().toString()
        );

        try {
            ObjectMapper mapper = new ObjectMapper();
            String auditJson = mapper.writeValueAsString(auditData);
            auditLogger.info(auditJson);
        } catch (Exception e) {
            logger.warn("Failed to audit configuration creation: {}", e.getMessage());
        }
    }

    private String maskUrl(String url) {
        try {
            URI uri = new URI(url);
            return uri.getScheme() + "://" + uri.getHost() + ":" + uri.getPort() + "/***";
        } catch (Exception e) {
            return "***";
        }
    }

    // Getters
    public String getServerUrl() { return serverUrl; }
    public String getAuthToken() { return authToken; }
    public String getBotId() { return botId; }
    public int getBeaconInterval() { return beaconInterval; }
    public int getJitterRange() { return jitterRange; }
    public int getRequestTimeout() { return requestTimeout; }
    public int getMaxRetries() { return maxRetries; }
    public boolean isLabMode() { return labMode; }
    public String getEnvironment() { return environment; }

    /**
     * 🎲 Get beacon interval with jitter
     */
    public int getBeaconIntervalWithJitter() {
        if (jitterRange <= 0) {
            return beaconInterval;
        }
        int jitter = (int) (Math.random() * jitterRange);
        return beaconInterval + jitter;
    }

    /**
     * ⏱️ Get request timeout as Duration
     */
    public Duration getRequestTimeoutDuration() {
        return Duration.ofMillis(requestTimeout);
    }

    /**
     * 📊 Configuration summary for logging
     */
    public String getSummary() {
        return String.format(
            "EnhancedConfig{environment='%s', botId='%s', beaconInterval=%dms, labMode=%s}",
            environment, botId, beaconInterval, labMode
        );
    }

    @Override
    public String toString() {
        return getSummary();
    }

    /**
     * 🚨 Configuration Exception
     */
    public static class ConfigurationException extends Exception {
        private static final long serialVersionUID = 1L;

        public ConfigurationException(String message) {
            super(message);
        }

        public ConfigurationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}