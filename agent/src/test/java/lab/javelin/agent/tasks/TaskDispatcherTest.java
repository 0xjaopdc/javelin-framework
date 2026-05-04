package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class TaskDispatcherTest {

    private TaskDispatcher taskDispatcher;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        taskDispatcher = new TaskDispatcher();
        objectMapper = new ObjectMapper();
    }

    @Test
    void testSysInfoTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute("sysinfo", params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("SYSTEM INFORMATION"));
        assertFalse(result.startsWith("ERROR"));
    }

    @Test
    void testShellTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'test'\"}");

        // When
        String result = taskDispatcher.execute("shell", params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("test") || result.contains("Exit Code"));
        assertFalse(result.startsWith("ERROR"));
    }

    @Test
    void testFileTaskDispatch() throws Exception {
        // Given - Test file listing of current directory
        JsonNode params = objectMapper.readTree("{\"action\": \"list\", \"path\": \".\"}");

        // When
        String result = taskDispatcher.execute("file", params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("DIRECTORY LISTING") || result.contains("ERROR"));
    }

    @Test
    void testCredentialTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"target\": \"ssh_keys\"}");

        // When
        String result = taskDispatcher.execute("credential", params);

        // Then
        assertNotNull(result);
        // Should return something (even if no credentials found)
        assertFalse(result.isEmpty());
    }

    @Test
    void testProcessTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"action\": \"list\"}");

        // When
        String result = taskDispatcher.execute("process", params);

        // Then
        assertNotNull(result);
        // Should attempt to list processes
        assertFalse(result.isEmpty());
    }

    @Test
    void testBrowserTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"browser\": \"chrome\", \"data_type\": \"passwords\"}");

        // When
        String result = taskDispatcher.execute("browser", params);

        // Then
        assertNotNull(result);
        // Should attempt browser data extraction (may fail if no browser found)
        assertFalse(result.isEmpty());
    }

    @Test
    void testScreenshotTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute("screenshot", params);

        // Then
        assertNotNull(result);
        // Should attempt screenshot (may fail in headless environment)
        assertFalse(result.isEmpty());
        assertTrue(result.contains("SCREENSHOT") || result.contains("ERROR"));
    }

    @Test
    void testWebcamTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute("webcam", params);

        // Then
        assertNotNull(result);
        // Should attempt webcam access (may fail if no camera)
        assertFalse(result.isEmpty());
        assertTrue(result.contains("WEBCAM") || result.contains("ERROR") || result.contains("camera"));
    }

    @Test
    void testShellSessionTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"action\": \"status\"}");

        // When
        String result = taskDispatcher.execute("shell_session", params);

        // Then
        assertNotNull(result);
        // Should check session status
        assertFalse(result.isEmpty());
        assertTrue(result.contains("session") || result.contains("Session"));
    }

    @Test
    void testSudoTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"action\": \"dump_passwords\"}");

        // When
        String result = taskDispatcher.execute("sudo", params);

        // Then
        assertNotNull(result);
        // Should attempt sudo password dumping
        assertFalse(result.isEmpty());
    }

    @Test
    void testPersistenceTaskDispatch() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"method\": \"list\"}");

        // When
        String result = taskDispatcher.execute("persistence", params);

        // Then
        assertNotNull(result);
        // Should list persistence methods
        assertFalse(result.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "sysinfo", "shell", "shell_session", "file", "screenshot", "webcam",
        "process", "sudo", "browser", "credential", "persistence"
    })
    void testAllValidTaskTypes(String taskType) throws Exception {
        // Given - Empty params should be handled by all tasks
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute(taskType, params);

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        // Should not throw exceptions
    }

    @Test
    void testUnknownTaskType() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute("unknown_task", params);

        // Then
        assertNotNull(result);
        assertTrue(result.startsWith("ERROR: Unknown task type"));
    }

    @Test
    void testNullTaskType() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute(null, params);

        // Then
        assertNotNull(result);
        assertTrue(result.startsWith("ERROR"));
    }

    @Test
    void testEmptyTaskType() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result = taskDispatcher.execute("", params);

        // Then
        assertNotNull(result);
        assertTrue(result.startsWith("ERROR"));
    }

    @Test
    void testNullParameters() throws Exception {
        // When & Then - Should handle null params gracefully
        assertDoesNotThrow(() -> {
            String result = taskDispatcher.execute("sysinfo", null);
            assertNotNull(result);
            // Should work for tasks that don't require params
        });
    }

    @Test
    void testCaseInsensitiveTaskTypes() throws Exception {
        // Given - Test case sensitivity
        JsonNode params = objectMapper.readTree("{}");

        // When
        String result1 = taskDispatcher.execute("SYSINFO", params);
        String result2 = taskDispatcher.execute("SysInfo", params);

        // Then
        assertNotNull(result1);
        assertNotNull(result2);
        // Behavior depends on implementation - may be case sensitive or not
        // At minimum, should not crash
    }

    @Test
    void testTaskExecutionIsolation() throws Exception {
        // Given - Test that tasks don't interfere with each other
        JsonNode sysInfoParams = objectMapper.readTree("{}");
        JsonNode shellParams = objectMapper.readTree("{\"command\": \"echo 'isolation test'\"}");

        // When
        String result1 = taskDispatcher.execute("sysinfo", sysInfoParams);
        String result2 = taskDispatcher.execute("shell", shellParams);

        // Then
        assertNotNull(result1);
        assertNotNull(result2);
        assertNotEquals(result1, result2);

        // Results should be task-specific
        assertTrue(result1.contains("SYSTEM INFORMATION"));
        assertTrue(result2.contains("isolation test") || result2.contains("Exit Code"));
    }

    @Test
    void testExceptionHandling() throws Exception {
        // Given - Test with params that might cause issues
        JsonNode malformedParams = objectMapper.readTree("{\"invalid\": \"data\", \"number\": \"not_a_number\"}");

        // When & Then - Should not crash on malformed params
        assertDoesNotThrow(() -> {
            String result = taskDispatcher.execute("sysinfo", malformedParams);
            assertNotNull(result);
            // Should handle gracefully, not crash
        });
    }

    @Test
    void testPerformanceWithMultipleDispatches() {
        // Given
        JsonNode params;
        try {
            params = objectMapper.readTree("{}");
        } catch (Exception e) {
            fail("Failed to create test params");
            return;
        }

        // When - Execute multiple dispatches
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10; i++) {
            try {
                String result = taskDispatcher.execute("sysinfo", params);
                assertNotNull(result);
            } catch (Exception e) {
                fail("Failed on iteration " + i + ": " + e.getMessage());
            }
        }

        long executionTime = System.currentTimeMillis() - startTime;

        // Then - Should complete reasonably fast
        assertTrue(executionTime < 10000, "Multiple dispatches took too long: " + executionTime + "ms");
    }

    @Test
    void testTaskTypeValidation() throws Exception {
        // Given - Test edge cases in task type validation
        JsonNode params = objectMapper.readTree("{}");

        String[] invalidTaskTypes = {
            "  sysinfo  ", // with spaces
            "sysinfo\n", // with newline
            "sys info", // with space
            "INVALID_TASK_TYPE_123"
        };

        // When & Then
        for (String taskType : invalidTaskTypes) {
            String result = taskDispatcher.execute(taskType, params);
            assertNotNull(result);

            // Should either handle gracefully or return error
            if (taskType.trim().equals("sysinfo")) {
                // If implementation trims, should work
                assertTrue(result.contains("SYSTEM INFORMATION") || result.startsWith("ERROR"));
            } else {
                // Should return error for invalid types
                assertTrue(result.startsWith("ERROR") || result.contains("Unknown"));
            }
        }
    }

    @Test
    void testEducationalTaskCoverage() throws Exception {
        // Given - Verify all educational tasks are available
        JsonNode params = objectMapper.readTree("{}");

        String[] educationalTasks = {
            "sysinfo",      // Information gathering
            "shell",        // Command execution
            "file",         // File operations
            "credential",   // Credential harvesting
            "process",      // Process manipulation
            "browser",      // Browser data extraction
            "screenshot",   // Visual surveillance
            "webcam",       // Camera access
            "persistence",  // Backdoor installation
            "sudo",         // Privilege escalation
            "shell_session" // Persistent shell
        };

        // When & Then - All educational tasks should be available
        for (String task : educationalTasks) {
            assertDoesNotThrow(() -> {
                String result = taskDispatcher.execute(task, params);
                assertNotNull(result, "Task " + task + " returned null");
                assertFalse(result.isEmpty(), "Task " + task + " returned empty result");
                assertFalse(result.startsWith("ERROR: Unknown task type"),
                    "Task " + task + " not recognized by dispatcher");
            });
        }
    }

    @Test
    void testSecurityTaskFunctionality() throws Exception {
        // Given - Test security-specific tasks work as expected
        JsonNode params = objectMapper.readTree("{}");

        // When & Then - Security tasks should demonstrate capabilities

        // Credential harvesting
        String credResult = taskDispatcher.execute("credential", params);
        assertNotNull(credResult);
        assertTrue(credResult.contains("SSH") || credResult.contains("credential") ||
                  credResult.contains("found") || credResult.contains("No"));

        // Process enumeration
        String procResult = taskDispatcher.execute("process", objectMapper.readTree("{\"action\": \"list\"}"));
        assertNotNull(procResult);
        assertFalse(procResult.isEmpty());

        // Educational verification: These tasks demonstrate real security capabilities
        // while maintaining educational safety
    }
}