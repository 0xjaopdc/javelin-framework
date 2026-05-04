package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.stream.Collectors;

public class FileTask implements TaskRunner {
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                            .withZone(ZoneId.systemDefault());

    public String execute(JsonNode params) throws Exception {
        String action = params.get("action").asText();

        return switch (action) {
            case "list" -> listDirectory(params);
            case "read" -> readFile(params);
            case "write" -> writeFile(params);
            default -> "ERROR: Unknown file action: " + action;
        };
    }

    private String listDirectory(JsonNode params) throws Exception {
        String pathStr = params.has("path") ? params.get("path").asText() : System.getProperty("user.dir");
        Path path = Paths.get(pathStr);

        if (!Files.exists(path)) {
            return "ERROR: Path does not exist: " + pathStr;
        }

        if (!Files.isDirectory(path)) {
            return "ERROR: Not a directory: " + pathStr;
        }

        File dir = path.toFile();
        File[] files = dir.listFiles();

        if (files == null) {
            return "ERROR: Cannot list directory (permission denied?)";
        }

        StringBuilder result = new StringBuilder();
        result.append("Directory: ").append(path.toAbsolutePath()).append("\n\n");

        // Sort: directories first, then files, both alphabetically
        Arrays.sort(files, (a, b) -> {
            if (a.isDirectory() && !b.isDirectory()) return -1;
            if (!a.isDirectory() && b.isDirectory()) return 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });

        for (File file : files) {
            String type = file.isDirectory() ? "[DIR]" : "[FILE]";
            String size = file.isDirectory() ? "-" : formatBytes(file.length());
            String modified = DATE_FORMAT.format(Instant.ofEpochMilli(file.lastModified()));

            result.append(String.format("%-6s %10s %s %s\n",
                    type, size, modified, file.getName()));
        }

        return result.toString();
    }

    private String readFile(JsonNode params) throws Exception {
        if (!params.has("path")) {
            return "ERROR: No path specified";
        }

        String pathStr = params.get("path").asText();
        Path path = Paths.get(pathStr);

        if (!Files.exists(path)) {
            return "ERROR: File does not exist: " + pathStr;
        }

        if (Files.isDirectory(path)) {
            return "ERROR: Cannot read directory as file: " + pathStr;
        }

        long size = Files.size(path);
        if (size > 1_000_000) { // 1MB limit
            return "ERROR: File too large (" + formatBytes(size) + "). Max 1MB.";
        }

        try {
            // Try to read as text first
            String content = Files.readString(path);

            // Check if it looks like binary
            if (containsBinary(content)) {
                // Return as base64 for binary files
                byte[] bytes = Files.readAllBytes(path);
                return "BINARY FILE (base64):\n" + Base64.getEncoder().encodeToString(bytes);
            } else {
                return "TEXT FILE:\n" + content;
            }

        } catch (IOException e) {
            return "ERROR: Cannot read file: " + e.getMessage();
        }
    }

    private String writeFile(JsonNode params) throws Exception {
        if (!params.has("path") || !params.has("content")) {
            return "ERROR: Both 'path' and 'content' required";
        }

        String pathStr = params.get("path").asText();
        String content = params.get("content").asText();
        Path path = Paths.get(pathStr);

        // Safety check - don't overwrite critical files
        String filename = path.getFileName().toString().toLowerCase();
        if (filename.contains("passwd") || filename.contains("shadow") ||
            filename.equals("sudoers") || filename.contains("authorized_keys")) {
            return "ERROR: Refusing to write to sensitive file: " + filename;
        }

        try {
            Files.writeString(path, content);
            return "File written successfully: " + path.toAbsolutePath();
        } catch (IOException e) {
            return "ERROR: Cannot write file: " + e.getMessage();
        }
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int z = (63 - Long.numberOfLeadingZeros(bytes)) / 10;
        return String.format("%.1f %sB", (double) bytes / (1L << (z * 10)), " KMGTPE".charAt(z));
    }

    private boolean containsBinary(String text) {
        // Simple heuristic: if more than 10% of chars are non-printable, consider binary
        long nonPrintable = text.chars()
                .filter(c -> c < 32 && c != '\n' && c != '\r' && c != '\t')
                .count();
        return (double) nonPrintable / text.length() > 0.1;
    }
}