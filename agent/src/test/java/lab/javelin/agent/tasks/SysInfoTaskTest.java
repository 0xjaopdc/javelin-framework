package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;

import static org.junit.jupiter.api.Assertions.*;

class SysInfoTaskTest {

    private SysInfoTask sysInfoTask;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        sysInfoTask = new SysInfoTask();
        objectMapper = new ObjectMapper();
    }

    @Test
    void testExecuteReturnsSystemInformation() throws Exception {
        // Given
        JsonNode emptyParams = objectMapper.readTree("{}");

        // When
        String result = sysInfoTask.execute(emptyParams);

        // Then
        assertNotNull(result);
        assertFalse(result.isEmpty());
        assertTrue(result.contains("SYSTEM INFORMATION"));
        assertTrue(result.contains("Hostname:"));
        assertTrue(result.contains("OS Name:"));
        assertTrue(result.contains("Username:"));
        assertTrue(result.contains("Java Version:"));
    }

    @Test
    void testSystemInfoContainsRequiredFields() throws Exception {
        // Given
        JsonNode emptyParams = objectMapper.readTree("{}");

        // When
        String result = sysInfoTask.execute(emptyParams);

        // Then - Verify all required fields are present
        String[] requiredFields = {
            "Hostname:", "OS Name:", "OS Version:", "Architecture:",
            "Java Version:", "Java Vendor:", "Username:", "User Home:",
            "Working Directory:", "Total Memory:", "Available Processors:"
        };

        for (String field : requiredFields) {
            assertTrue(result.contains(field),
                "System info should contain field: " + field);
        }
    }

    @Test
    void testNetworkInterfacesSection() throws Exception {
        // Given
        JsonNode emptyParams = objectMapper.readTree("{}");

        // When
        String result = sysInfoTask.execute(emptyParams);

        // Then
        assertTrue(result.contains("NETWORK INTERFACES"));
        // Should contain at least loopback interface
        assertTrue(result.contains("127.0.0.1") || result.contains("::1"));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void testEnvironmentVariablesSection() throws Exception {
        // Given
        JsonNode emptyParams = objectMapper.readTree("{}");

        // When
        String result = sysInfoTask.execute(emptyParams);

        // Then
        assertTrue(result.contains("ENVIRONMENT VARIABLES"));
        assertTrue(result.contains("USER=") || result.contains("HOME="));
        assertTrue(result.contains("PATH="));
    }

    @Test
    void testExecuteHandlesNullParams() {
        // When & Then - Should not throw exception
        assertDoesNotThrow(() -> {
            String result = sysInfoTask.execute(null);
            assertNotNull(result);
            assertFalse(result.isEmpty());
        });
    }

    @Test
    void testMemoryInformationIsNumeric() throws Exception {
        // Given
        JsonNode emptyParams = objectMapper.readTree("{}");

        // When
        String result = sysInfoTask.execute(emptyParams);

        // Then - Extract memory info and verify it's numeric
        String[] lines = result.split("\n");
        for (String line : lines) {
            if (line.contains("Total Memory:")) {
                String memoryPart = line.split(":")[1].trim().replace(" MB", "");
                assertDoesNotThrow(() -> Integer.parseInt(memoryPart));
                assertTrue(Integer.parseInt(memoryPart) > 0);
            }
        }
    }

    @Test
    void testProcessorCountIsValid() throws Exception {
        // Given
        JsonNode emptyParams = objectMapper.readTree("{}");

        // When
        String result = sysInfoTask.execute(emptyParams);

        // Then - Extract processor count and verify it's valid
        String[] lines = result.split("\n");
        for (String line : lines) {
            if (line.contains("Available Processors:")) {
                String procCount = line.split(":")[1].trim();
                int processors = Integer.parseInt(procCount);
                assertTrue(processors > 0, "Processor count should be positive");
                assertTrue(processors <= 256, "Processor count should be reasonable");
            }
        }
    }
}