package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class ShellTask implements TaskRunner {
    private static final Logger log = Logger.getLogger(ShellTask.class.getName());
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    public String execute(JsonNode params) throws Exception {
        String command = params.get("command").asText();

        if (command == null || command.trim().isEmpty()) {
            return "ERROR: No command specified";
        }

        log.info("Executing shell command: " + command);

        // Determine shell based on OS
        String[] shellCommand;
        String os = System.getProperty("os.name").toLowerCase();

        if (os.contains("win")) {
            shellCommand = new String[]{"cmd", "/c", command};
        } else {
            shellCommand = new String[]{"/bin/sh", "-c", command};
        }

        ProcessBuilder pb = new ProcessBuilder(shellCommand);
        pb.redirectErrorStream(true); // Merge stderr into stdout

        Process process = pb.start();

        // Read output
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {

            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");

                // Prevent huge outputs
                if (output.length() > 10_000) {
                    output.append("\n[Output truncated - too large]\n");
                    break;
                }
            }
        }

        // Wait for completion with timeout
        boolean finished = process.waitFor(TIMEOUT.toSeconds(), TimeUnit.SECONDS);

        if (!finished) {
            process.destroyForcibly();
            output.append("\n[Command timed out after ")
                  .append(TIMEOUT.toSeconds())
                  .append(" seconds]\n");
        }

        int exitCode = process.exitValue();
        String result = output.toString();

        if (result.isEmpty()) {
            result = "[No output]";
        }

        return String.format("Exit code: %d\nOutput:\n%s", exitCode, result);
    }
}