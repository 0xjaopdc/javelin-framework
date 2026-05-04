package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Main task dispatcher
 */
public class TaskDispatcher {
    private static final java.util.logging.Logger log = java.util.logging.Logger.getLogger(TaskDispatcher.class.getName());

    public String execute(String taskType, JsonNode params) {
        try {
            TaskRunner task = switch (taskType) {
                case "sysinfo" -> new SysInfoTask();
                case "shell" -> new ShellTask();
                case "shell_session" -> new ShellSessionTask();
                case "sudo" -> new SudoTask();
                case "browser" -> new BrowserTask();
                case "credential" -> new CredentialTask();
                case "process" -> new ProcessTask();
                case "persistence" -> new PersistenceTask();
                case "file" -> new FileTask();
                case "screenshot" -> new ScreenshotTask();
                case "webcam" -> new WebcamTask();
                default -> {
                    log.warning("Unknown task type: " + taskType);
                    yield null;
                }
            };

            if (task == null) {
                return "ERROR: Unknown task type: " + taskType;
            }

            return task.execute(params);

        } catch (Exception e) {
            log.severe("Task execution failed: " + e.getMessage());
            return "ERROR: " + e.getMessage();
        }
    }
}