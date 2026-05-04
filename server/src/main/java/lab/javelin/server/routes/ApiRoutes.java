package lab.javelin.server.routes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.http.Context;
import lab.javelin.server.Config;
import lab.javelin.server.model.Bot;
import lab.javelin.server.model.Task;
import lab.javelin.server.store.Store;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class ApiRoutes {
    private static final Logger log = Logger.getLogger(ApiRoutes.class.getName());

    private final Config config;
    private final Store store;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ApiRoutes(Config config, Store store) {
        this.config = config;
        this.store = store;
    }

    public void register(Javalin app) {
        // Middleware for auth
        app.before("/api/*", this::authenticateRequest);

        // Bot management
        app.post("/api/bots/register", this::registerBot);
        app.get("/api/beacon", this::beacon);

        // Task management
        app.post("/api/tasks", this::createTask);
        app.post("/api/results", this::submitResult);

        // Admin endpoints for Web UI
        app.get("/api/admin/bots", this::listBots);
        app.get("/api/admin/tasks", this::listTasks);
    }

    private void authenticateRequest(Context ctx) {
        String authHeader = ctx.header("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            ctx.status(401).result("Unauthorized: Missing or invalid Authorization header");
            return;
        }

        String token = authHeader.substring(7);
        if (!config.getAuthToken().equals(token)) {
            ctx.status(401).result("Unauthorized: Invalid token");
            return;
        }
    }

    private void registerBot(Context ctx) {
        try {
            JsonNode body = objectMapper.readTree(ctx.body());

            Bot bot = new Bot(
                body.get("id").asText(),
                body.get("os").asText(),
                body.get("java").asText(),
                body.get("user").asText()
            );

            store.upsertBot(bot);

            log.info("Bot registered: " + bot.getId());
            ctx.json(Map.of("status", "registered"));

        } catch (Exception e) {
            log.severe("Registration failed: " + e.getMessage());
            ctx.status(400).result("Bad request: " + e.getMessage());
        }
    }

    private void beacon(Context ctx) {
        try {
            String botId = ctx.header("X-Bot-ID");
            if (botId == null) {
                ctx.status(400).result("Missing X-Bot-ID header");
                return;
            }

            // Update last seen
            Bot bot = store.getBot(botId);
            if (bot != null) {
                bot.setLastSeen(java.time.Instant.now());
                store.upsertBot(bot);
            }

            // Get pending tasks
            List<Task> pendingTasks = store.getPendingTasks(botId);

            // Mark tasks as sent (you might want to add a "sent" status)
            for (Task task : pendingTasks) {
                // For now, we'll keep them as pending until we get results
            }

            ctx.json(Map.of(
                "status", "ok",
                "tasks", pendingTasks
            ));

        } catch (Exception e) {
            log.severe("Beacon error: " + e.getMessage());
            ctx.status(500).result("Internal error");
        }
    }

    private void createTask(Context ctx) {
        try {
            JsonNode body = objectMapper.readTree(ctx.body());

            String botId = body.get("botId").asText();
            String type = body.get("type").asText();
            JsonNode params = body.get("params");

            Task task = new Task(botId, type, params);
            String taskId = store.createTask(task);

            if (taskId != null) {
                log.info("Task created: " + taskId + " for bot " + botId + " (type: " + type + ")");
                ctx.json(Map.of("taskId", taskId, "status", "created"));
            } else {
                ctx.status(500).result("Failed to create task");
            }

        } catch (Exception e) {
            log.severe("Task creation failed: " + e.getMessage());
            ctx.status(400).result("Bad request: " + e.getMessage());
        }
    }

    private void submitResult(Context ctx) {
        try {
            JsonNode body = objectMapper.readTree(ctx.body());

            String taskId = body.get("taskId").asText();
            String status = body.get("status").asText();
            String output = body.get("output").asText();

            store.completeTask(taskId, status, output);

            log.info("Task result received: " + taskId + " (" + status + ")");
            ctx.json(Map.of("status", "received"));

        } catch (Exception e) {
            log.severe("Result submission failed: " + e.getMessage());
            ctx.status(400).result("Bad request: " + e.getMessage());
        }
    }

    private void listBots(Context ctx) {
        try {
            List<Bot> bots = store.getAllBots();
            ctx.json(bots);
        } catch (Exception e) {
            log.severe("Failed to list bots: " + e.getMessage());
            ctx.status(500).result("Internal error");
        }
    }

    private void listTasks(Context ctx) {
        try {
            int limit = 50; // Default limit
            String limitParam = ctx.queryParam("limit");
            if (limitParam != null) {
                try {
                    limit = Integer.parseInt(limitParam);
                    if (limit > 200) limit = 200; // Max limit
                } catch (NumberFormatException e) {
                    // Use default
                }
            }

            List<Task> tasks = store.getRecentTasks(limit);
            ctx.json(tasks);
        } catch (Exception e) {
            log.severe("Failed to list tasks: " + e.getMessage());
            ctx.status(500).result("Internal error");
        }
    }
}