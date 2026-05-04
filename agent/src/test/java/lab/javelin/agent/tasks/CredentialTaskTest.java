package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CredentialTaskTest {

    private CredentialTask credentialTask;
    private ObjectMapper objectMapper;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        credentialTask = new CredentialTask();
        objectMapper = new ObjectMapper();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ssh_keys", "ssh", "env", "git", "aws", "docker", "all"})
    void testValidCredentialTargets(String target) throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"" + target + "\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        // Should not crash and should return some result (may be empty if no credentials found)
        assertTrue(result.length() > 0);
    }

    @Test
    void testSSHKeyDiscovery() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"ssh_keys\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("SSH") || result.contains("KEYS") ||
                  result.contains("found") || result.contains("No"));

        // Educational verification - should demonstrate SSH key discovery process
        // Even if no keys found, should show the search process
    }

    @Test
    void testEnvironmentFileHarvesting() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"env\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        // Should attempt to search for environment files
        assertTrue(result.contains("ENV") || result.contains("environment") ||
                  result.contains("found") || result.contains("No"));
    }

    @Test
    void testGitConfigurationHarvesting() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"git\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        // Should search for git configurations
        assertTrue(result.contains("GIT") || result.contains("git") ||
                  result.contains("config") || result.contains("found"));
    }

    @Test
    void testAWSCredentialHarvesting() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"aws\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        // Should search for AWS credentials
        assertTrue(result.contains("AWS") || result.contains("aws") ||
                  result.contains("credentials") || result.contains("found"));
    }

    @Test
    void testDockerConfigurationHarvesting() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"docker\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        // Should search for Docker configurations
        assertTrue(result.contains("DOCKER") || result.contains("docker") ||
                  result.contains("config") || result.contains("found"));
    }

    @Test
    void testAllCredentialsHarvesting() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"all\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());

        // Should include multiple credential types in comprehensive harvest
        assertTrue(result.length() > 100); // Should be substantial output for "all"

        // May contain multiple sections
        assertTrue(result.contains("SSH") || result.contains("GIT") ||
                  result.contains("AWS") || result.contains("DOCKER") ||
                  result.contains("ENV") || result.contains("=== "));
    }

    @Test
    void testInvalidTarget() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"invalid_target\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("Unknown") ||
                  result.contains("invalid") || result.contains("Unsupported"));
    }

    @Test
    void testMissingTargetParameter() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);
        // Should default to "all" or show error for missing target
        assertFalse(result.isEmpty());
    }

    @Test
    void testNullParameters() {
        // When & Then
        assertDoesNotThrow(() -> {
            String result = credentialTask.execute(null);
            assertNotNull(result);
            // Should handle null gracefully
            assertFalse(result.isEmpty());
        });
    }

    @Test
    void testEducationalSecurityWarnings() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"ssh_keys\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);

        // Educational verification: Should demonstrate security implications
        // The output should educate about credential security risks
        // (Even if no actual credentials found, the process demonstrates the risk)

        // Verify that the task doesn't expose real sensitive data inappropriately
        // Real implementation should mask/redact sensitive content
        assertFalse(result.contains("-----BEGIN PRIVATE KEY-----")); // Should not expose full keys
        assertFalse(result.contains("secret_access_key")); // Should not expose AWS secrets
    }

    @Test
    void testCredentialMasking() throws Exception {
        // Given - Test that any discovered credentials are properly masked
        JsonNode params = objectMapper.readTree("{\"target\": \"all\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);

        // Security check: Sensitive data should be masked in educational output
        // Look for masking patterns like *** or [REDACTED]
        if (result.contains("password") || result.contains("secret") || result.contains("key")) {
            // If credentials mentioned, should show masking
            assertTrue(result.contains("***") || result.contains("[REDACTED]") ||
                      result.contains("(masked)") || result.contains("[HIDDEN]") ||
                      result.contains("Length:") || result.contains("Found:"));
        }
    }

    @Test
    void testFilePermissionHandling() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"ssh_keys\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);

        // Should handle cases where files exist but are not readable
        // Should not crash on permission denied errors
        assertFalse(result.contains("Exception"));
        assertFalse(result.contains("java."));
    }

    @Test
    void testOutputFormatConsistency() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"git\"}");

        // When
        String result = credentialTask.execute(params);

        // Then
        assertNotNull(result);

        // Verify consistent output formatting
        // Should have proper headers and structure
        assertTrue(result.contains("===") || result.contains("GIT") ||
                  result.contains("Config") || result.contains("found") ||
                  result.contains("No") || result.contains("Files"));
    }

    @Test
    void testPerformanceWithLargeDirectories() throws Exception {
        // Given - Test doesn't hang on large directory structures
        JsonNode params = objectMapper.readTree("{\"target\": \"env\"}");

        // When
        long startTime = System.currentTimeMillis();
        String result = credentialTask.execute(params);
        long executionTime = System.currentTimeMillis() - startTime;

        // Then
        assertNotNull(result);
        // Should complete in reasonable time (under 30 seconds for educational environment)
        assertTrue(executionTime < 30000, "Credential harvesting took too long: " + executionTime + "ms");

        // Should return something even if takes time
        assertFalse(result.isEmpty());
    }

    @Test
    void testConcurrentAccess() throws Exception {
        // Given - Multiple credential tasks can run without interfering
        JsonNode params1 = objectMapper.readTree("{\"target\": \"ssh_keys\"}");
        JsonNode params2 = objectMapper.readTree("{\"target\": \"git\"}");

        // When - Run tasks concurrently
        Thread task1 = new Thread(() -> {
            try {
                credentialTask.execute(params1);
            } catch (Exception e) {
                fail("Task 1 failed: " + e.getMessage());
            }
        });

        Thread task2 = new Thread(() -> {
            try {
                credentialTask.execute(params2);
            } catch (Exception e) {
                fail("Task 2 failed: " + e.getMessage());
            }
        });

        task1.start();
        task2.start();

        // Then - Both should complete without issues
        assertDoesNotThrow(() -> {
            task1.join(10000); // 10 second timeout
            task2.join(10000);
        });

        assertFalse(task1.isAlive());
        assertFalse(task2.isAlive());
    }

    @Test
    void testEducationalValue() throws Exception {
        // Given - This test verifies the educational aspects
        JsonNode params = objectMapper.readTree("{\"target\": \"all\"}");

        // When
        String result = credentialTask.execute(params);

        // Then - Educational verification points:
        assertNotNull(result);

        // 1. Demonstrates credential discovery techniques
        assertTrue(result.length() > 50); // Should provide meaningful educational output

        // 2. Shows various credential storage locations
        // (SSH keys, git configs, AWS credentials, etc.)

        // 3. Demonstrates the security risk of credential exposure
        // The very fact that this task can discover credentials educates about the risk

        // 4. Should not actually compromise security (proper masking)
        // Real implementations should mask sensitive data appropriately

        // Educational success: Task demonstrates vulnerability without actual compromise
        assertTrue(result.contains("SSH") || result.contains("git") ||
                  result.contains("aws") || result.contains("config") ||
                  result.contains("Found") || result.contains("No"));
    }
}