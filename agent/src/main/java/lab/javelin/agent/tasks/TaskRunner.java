package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Interface for all task implementations
 */
public interface TaskRunner {
    String execute(JsonNode params) throws Exception;
}