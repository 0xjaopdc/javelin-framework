package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileTaskTest {

    private FileTask fileTask;
    private ObjectMapper objectMapper;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        fileTask = new FileTask();
        objectMapper = new ObjectMapper();
    }

    @Test
    void testReadExistingFile() throws Exception {
        // Given - Create a test file
        Path testFile = tempDir.resolve("test.txt");
        String content = "Educational file content for security demonstration";
        Files.write(testFile, content.getBytes());

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + testFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("FILE CONTENT"));
        assertTrue(result.contains(content));
        assertTrue(result.contains("FILE SIZE"));
    }

    @Test
    void testReadNonExistentFile() throws Exception {
        // Given - Non-existent file path
        Path nonExistentFile = tempDir.resolve("nonexistent.txt");
        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + nonExistentFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("not found") || result.contains("does not exist"));
    }

    @Test
    void testWriteNewFile() throws Exception {
        // Given
        Path newFile = tempDir.resolve("newfile.txt");
        String contentToWrite = "This is educational content written by FileTask";

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"write\", \"path\": \"" + newFile.toString().replace("\\", "\\\\") +
            "\", \"content\": \"" + contentToWrite + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("successfully") || result.contains("written") || !result.contains("ERROR"));

        // Verify file was actually created
        assertTrue(Files.exists(newFile));
        String writtenContent = Files.readString(newFile);
        assertEquals(contentToWrite, writtenContent);
    }

    @Test
    void testWriteFileInvalidPath() throws Exception {
        // Given - Invalid path (trying to write to a directory that doesn't exist)
        String invalidPath = "/nonexistent/directory/file.txt";
        JsonNode params = objectMapper.readTree(
            "{\"action\": \"write\", \"path\": \"" + invalidPath +
            "\", \"content\": \"test content\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("failed") || result.contains("cannot"));
    }

    @Test
    void testListDirectory() throws Exception {
        // Given - Create test files in directory
        Files.write(tempDir.resolve("file1.txt"), "content1".getBytes());
        Files.write(tempDir.resolve("file2.log"), "content2".getBytes());
        Files.createDirectory(tempDir.resolve("subdir"));

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"list\", \"path\": \"" + tempDir.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("DIRECTORY LISTING"));
        assertTrue(result.contains("file1.txt"));
        assertTrue(result.contains("file2.log"));
        assertTrue(result.contains("subdir"));
        assertTrue(result.contains("Type"));
        assertTrue(result.contains("Size"));
    }

    @Test
    void testListNonExistentDirectory() throws Exception {
        // Given - Non-existent directory
        Path nonExistentDir = tempDir.resolve("nonexistent");
        JsonNode params = objectMapper.readTree(
            "{\"action\": \"list\", \"path\": \"" + nonExistentDir.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("not found") || result.contains("does not exist"));
    }

    @Test
    void testDeleteExistingFile() throws Exception {
        // Given - Create a file to delete
        Path fileToDelete = tempDir.resolve("delete_me.txt");
        Files.write(fileToDelete, "temporary content".getBytes());
        assertTrue(Files.exists(fileToDelete)); // Verify it exists

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"delete\", \"path\": \"" + fileToDelete.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("successfully") || result.contains("deleted") || !result.contains("ERROR"));

        // Verify file was actually deleted
        assertFalse(Files.exists(fileToDelete));
    }

    @Test
    void testDeleteNonExistentFile() throws Exception {
        // Given - Non-existent file
        Path nonExistentFile = tempDir.resolve("nonexistent_delete.txt");
        JsonNode params = objectMapper.readTree(
            "{\"action\": \"delete\", \"path\": \"" + nonExistentFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("not found") || result.contains("does not exist"));
    }

    @Test
    void testInvalidAction() throws Exception {
        // Given - Invalid action
        JsonNode params = objectMapper.readTree(
            "{\"action\": \"invalid_action\", \"path\": \"" + tempDir.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("Unknown") || result.contains("invalid"));
    }

    @Test
    void testMissingActionParameter() throws Exception {
        // Given - Missing action parameter
        JsonNode params = objectMapper.readTree(
            "{\"path\": \"" + tempDir.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("required") || result.contains("missing"));
    }

    @Test
    void testMissingPathParameter() throws Exception {
        // Given - Missing path parameter
        JsonNode params = objectMapper.readTree("{\"action\": \"read\"}");

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("required") || result.contains("missing"));
    }

    @Test
    void testWriteMissingContentParameter() throws Exception {
        // Given - Write action without content
        JsonNode params = objectMapper.readTree(
            "{\"action\": \"write\", \"path\": \"" + tempDir.resolve("test.txt").toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("ERROR") || result.contains("required") || result.contains("content"));
    }

    @Test
    void testNullParameters() {
        // When & Then
        assertDoesNotThrow(() -> {
            String result = fileTask.execute(null);
            assertNotNull(result);
            assertTrue(result.contains("ERROR"));
        });
    }

    @Test
    void testBinaryFileHandling() throws Exception {
        // Given - Create a binary file
        Path binaryFile = tempDir.resolve("binary.bin");
        byte[] binaryData = {0x00, 0x01, 0x02, (byte)0xFF, (byte)0xFE, (byte)0xFD};
        Files.write(binaryFile, binaryData);

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + binaryFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        // Should handle binary files gracefully (may show as Base64 or indicate binary)
        assertTrue(result.contains("FILE CONTENT") || result.contains("binary") || result.contains("Base64"));
    }

    @Test
    void testLargeFileHandling() throws Exception {
        // Given - Create a larger file (but not too large for test)
        Path largeFile = tempDir.resolve("large.txt");
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            content.append("Educational line ").append(i).append(" for file operation testing.\n");
        }
        Files.write(largeFile, content.toString().getBytes());

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + largeFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("FILE CONTENT"));
        // Should handle larger files (may truncate or show size)
        assertTrue(result.contains("Educational line"));
    }

    @Test
    void testSpecialCharactersInPath() throws Exception {
        // Given - File with special characters in name
        Path specialFile = tempDir.resolve("test file with spaces & special chars.txt");
        String content = "Educational content";
        Files.write(specialFile, content.getBytes());

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + specialFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("FILE CONTENT"));
        assertTrue(result.contains(content));
    }

    @Test
    void testEmptyFileHandling() throws Exception {
        // Given - Empty file
        Path emptyFile = tempDir.resolve("empty.txt");
        Files.createFile(emptyFile);

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + emptyFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains("FILE CONTENT"));
        assertTrue(result.contains("FILE SIZE"));
        // Should handle empty files gracefully
        assertTrue(result.contains("0") || result.contains("empty"));
    }

    @Test
    void testEducationalSecurityAwareness() throws Exception {
        // Given - Demonstrate file access capabilities
        Path educationalFile = tempDir.resolve("security_demo.txt");
        String educationalContent = "This demonstrates file access capabilities in security testing";
        Files.write(educationalFile, educationalContent.getBytes());

        JsonNode params = objectMapper.readTree(
            "{\"action\": \"read\", \"path\": \"" + educationalFile.toString().replace("\\", "\\\\") + "\"}"
        );

        // When
        String result = fileTask.execute(params);

        // Then
        assertNotNull(result);
        assertTrue(result.contains(educationalContent));

        // Verify educational context is maintained - the test demonstrates:
        // 1. File access capabilities
        // 2. Content extraction abilities
        // 3. File system enumeration potential
        assertTrue(result.length() > educationalContent.length()); // Should include metadata
    }
}