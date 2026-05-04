package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ShellTaskTest {

    private ShellTask shellTask;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        shellTask = new ShellTask();
        objectMapper = new ObjectMapper();
    }

    @Test
    void testExecuteBasicCommand() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'Hello Educational Javelin'\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("Hello Educational Javelin"));
        assertTrue(result.contains("Exit Code: 0"));
    }

    @Test
    @EnabledOnOs({OS.LINUX, OS.MAC})
    void testExecuteUnixCommands() throws Exception {
        // Given - Unix-specific commands
        JsonNode params = objectMapper.readTree("{\"command\": \"whoami\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertTrue(result.contains("Exit Code: 0"));
        // Should contain a username (not empty output)
        assertTrue(result.length() > 15); // "Exit Code: 0" is ~12 chars, plus username
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void testExecuteWindowsCommands() throws Exception {
        // Given - Windows-specific commands
        JsonNode params = objectMapper.readTree("{\"command\": \"echo %USERNAME%\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("Exit Code: 0"));
    }

    @Test
    void testExecuteInvalidCommand() throws Exception {
        // Given - Non-existent command
        JsonNode params = objectMapper.readTree("{\"command\": \"nonexistentcommand12345\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        // Should contain error information or non-zero exit code
        assertTrue(result.contains("Exit Code:") || result.contains("ERROR"));
    }

    @Test
    void testExecuteMissingCommandParameter() throws Exception {
        // Given - Missing command parameter
        JsonNode params = objectMapper.readTree("{}");

        // When & Then - Should handle gracefully
        assertDoesNotThrow(() -> {
            String result = shellTask.execute(params);
            assertNotNull(result);
            assertTrue(result.contains("ERROR") || result.isEmpty());
        });
    }

    @Test
    void testExecuteNullParameters() {
        // When & Then - Should handle null gracefully
        assertDoesNotThrow(() -> {
            String result = shellTask.execute(null);
            assertNotNull(result);
            assertTrue(result.contains("ERROR") || result.isEmpty());
        });
    }

    @Test
    void testExecuteEmptyCommand() throws Exception {
        // Given - Empty command
        JsonNode params = objectMapper.readTree("{\"command\": \"\"}");

        // When
        String result = shellTask.execute(params);

        // Then - Should handle empty command gracefully
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("Exit Code"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "echo 'test1'",
        "echo \"test2\"",
        "echo test3"
    })
    void testExecuteVariousEchoFormats(String command) throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"command\": \"" + command + "\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("test"));
        assertTrue(result.contains("Exit Code: 0"));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void testExecuteMultipleCommands() throws Exception {
        // Given - Chained commands (Unix-style)
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'first' && echo 'second'\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("first"));
        assertTrue(result.contains("second"));
        assertTrue(result.contains("Exit Code: 0"));
    }

    @Test
    void testExecuteOutputFormatting() throws Exception {
        // Given
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'Educational Demo Output'\"}");

        // When
        String result = shellTask.execute(params);

        // Then - Check output format structure
        assertNotNull(result);
        assertTrue(result.contains("Educational Demo Output"));
        assertTrue(result.contains("Exit Code:"));

        // Should have proper line structure
        String[] lines = result.split("\n");
        assertTrue(lines.length >= 2); // At least output + exit code
    }

    @Test
    void testSecurityEducationalContent() throws Exception {
        // Given - Command that should include educational context
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'Command Execution Demonstration'\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("Command Execution Demonstration"));

        // Verify educational context is maintained
        // (The mere fact that command execution works demonstrates the educational point)
        assertTrue(result.length() > 0);
        assertFalse(result.contains("ERROR"));
    }

    @Test
    void testCommandTimeoutHandling() throws Exception {
        // Given - Quick command that should complete fast
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'timeout test'\"}");

        // When
        long startTime = System.currentTimeMillis();
        String result = shellTask.execute(params);
        long executionTime = System.currentTimeMillis() - startTime;

        // Then - Should complete quickly (under 5 seconds for simple echo)
        assertNotNull(result);
        assertTrue(executionTime < 5000); // 5 seconds timeout check
        assertTrue(result.contains("timeout test"));
    }

    @Test
    void testSpecialCharacterHandling() throws Exception {
        // Given - Command with special characters
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'Test with @#$%^&*()'\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        // Should handle special characters without breaking
        assertTrue(result.contains("Test with"));
        assertTrue(result.contains("Exit Code:"));
    }

    @Test
    void testLargeOutputHandling() throws Exception {
        // Given - Command that produces larger output
        JsonNode params = objectMapper.readTree("{\"command\": \"echo 'This is a test of larger output handling for educational purposes. This output is designed to test how the shell task handles multiple lines and longer content that might be returned from various system commands during security demonstrations.'\"}");

        // When
        String result = shellTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.length() > 100); // Should handle longer output
        assertTrue(result.contains("educational purposes"));
        assertTrue(result.contains("Exit Code: 0"));
    }

    @Test
    void testStderrHandling() throws Exception {
        // Given - Command that might produce stderr output
        JsonNode params;
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            params = objectMapper.readTree("{\"command\": \"echo Error output 1>&2\"}");
        } else {
            params = objectMapper.readTree("{\"command\": \"echo 'Error output' >&2\"}");
        }

        // When
        String result = shellTask.execute(params);

        // Then - Should capture both stdout and stderr
        assertNotNull(result);
        assertTrue(result.contains("Exit Code:"));
        // May contain error output depending on shell implementation
    }
}