package lab.javelin.server.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import lab.javelin.server.model.Bot;
import lab.javelin.server.model.Task;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.logging.Logger;

public class Store {
    private static final Logger log = Logger.getLogger(Store.class.getName());
    private final String dbPath;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public Store() {
        this.dbPath = "jdbc:sqlite:javelin-server.db";
        initializeDatabase();
    }

    private void initializeDatabase() {
        try (Connection conn = DriverManager.getConnection(dbPath)) {
            // Bots table
            conn.createStatement().execute("""
                CREATE TABLE IF NOT EXISTS bots (
                    id TEXT PRIMARY KEY,
                    os TEXT,
                    java_version TEXT,
                    user_name TEXT,
                    last_seen INTEGER,
                    created_at INTEGER
                )
            """);

            // Tasks table
            conn.createStatement().execute("""
                CREATE TABLE IF NOT EXISTS tasks (
                    id TEXT PRIMARY KEY,
                    bot_id TEXT,
                    type TEXT,
                    params TEXT,
                    status TEXT,
                    output TEXT,
                    created_at INTEGER,
                    completed_at INTEGER,
                    FOREIGN KEY(bot_id) REFERENCES bots(id)
                )
            """);

            log.info("Database initialized at: " + dbPath);

        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    // Bot operations
    public void upsertBot(Bot bot) {
        String sql = """
            INSERT OR REPLACE INTO bots (id, os, java_version, user_name, last_seen, created_at)
            VALUES (?, ?, ?, ?, ?, COALESCE((SELECT created_at FROM bots WHERE id = ?), ?))
        """;

        try (Connection conn = DriverManager.getConnection(dbPath);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            long now = Instant.now().toEpochMilli();

            stmt.setString(1, bot.getId());
            stmt.setString(2, bot.getOs());
            stmt.setString(3, bot.getJavaVersion());
            stmt.setString(4, bot.getUserName());
            stmt.setLong(5, now);
            stmt.setString(6, bot.getId()); // for COALESCE
            stmt.setLong(7, now);

            stmt.executeUpdate();

        } catch (SQLException e) {
            log.severe("Failed to upsert bot: " + e.getMessage());
        }
    }

    public List<Bot> getAllBots() {
        List<Bot> bots = new ArrayList<>();
        String sql = "SELECT * FROM bots ORDER BY last_seen DESC";

        try (Connection conn = DriverManager.getConnection(dbPath);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Bot bot = new Bot();
                bot.setId(rs.getString("id"));
                bot.setOs(rs.getString("os"));
                bot.setJavaVersion(rs.getString("java_version"));
                bot.setUserName(rs.getString("user_name"));
                bot.setLastSeen(Instant.ofEpochMilli(rs.getLong("last_seen")));
                bot.setCreatedAt(Instant.ofEpochMilli(rs.getLong("created_at")));
                bots.add(bot);
            }

        } catch (SQLException e) {
            log.severe("Failed to get bots: " + e.getMessage());
        }

        return bots;
    }

    public Bot getBot(String botId) {
        String sql = "SELECT * FROM bots WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(dbPath);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, botId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                Bot bot = new Bot();
                bot.setId(rs.getString("id"));
                bot.setOs(rs.getString("os"));
                bot.setJavaVersion(rs.getString("java_version"));
                bot.setUserName(rs.getString("user_name"));
                bot.setLastSeen(Instant.ofEpochMilli(rs.getLong("last_seen")));
                bot.setCreatedAt(Instant.ofEpochMilli(rs.getLong("created_at")));
                return bot;
            }

        } catch (SQLException e) {
            log.severe("Failed to get bot: " + e.getMessage());
        }

        return null;
    }

    // Task operations
    public String createTask(Task task) {
        String sql = """
            INSERT INTO tasks (id, bot_id, type, params, status, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DriverManager.getConnection(dbPath);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String taskId = UUID.randomUUID().toString();
            task.setId(taskId);
            task.setStatus("pending");
            task.setCreatedAt(Instant.now());

            stmt.setString(1, taskId);
            stmt.setString(2, task.getBotId());
            stmt.setString(3, task.getType());
            stmt.setString(4, objectMapper.writeValueAsString(task.getParams()));
            stmt.setString(5, task.getStatus());
            stmt.setLong(6, task.getCreatedAt().toEpochMilli());

            stmt.executeUpdate();
            return taskId;

        } catch (Exception e) {
            log.severe("Failed to create task: " + e.getMessage());
            return null;
        }
    }

    public List<Task> getPendingTasks(String botId) {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT * FROM tasks WHERE bot_id = ? AND status = 'pending' ORDER BY created_at";

        try (Connection conn = DriverManager.getConnection(dbPath);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, botId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Task task = new Task();
                task.setId(rs.getString("id"));
                task.setBotId(rs.getString("bot_id"));
                task.setType(rs.getString("type"));
                task.setParams(objectMapper.readTree(rs.getString("params")));
                task.setStatus(rs.getString("status"));
                task.setCreatedAt(Instant.ofEpochMilli(rs.getLong("created_at")));
                tasks.add(task);
            }

        } catch (Exception e) {
            log.severe("Failed to get pending tasks: " + e.getMessage());
        }

        return tasks;
    }

    public void completeTask(String taskId, String status, String output) {
        String sql = """
            UPDATE tasks SET status = ?, output = ?, completed_at = ?
            WHERE id = ?
        """;

        try (Connection conn = DriverManager.getConnection(dbPath);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setString(2, output);
            stmt.setLong(3, Instant.now().toEpochMilli());
            stmt.setString(4, taskId);

            stmt.executeUpdate();

        } catch (SQLException e) {
            log.severe("Failed to complete task: " + e.getMessage());
        }
    }

    public List<Task> getRecentTasks(int limit) {
        List<Task> tasks = new ArrayList<>();
        String sql = "SELECT * FROM tasks ORDER BY created_at DESC LIMIT ?";

        try (Connection conn = DriverManager.getConnection(dbPath);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Task task = new Task();
                task.setId(rs.getString("id"));
                task.setBotId(rs.getString("bot_id"));
                task.setType(rs.getString("type"));
                task.setParams(objectMapper.readTree(rs.getString("params")));
                task.setStatus(rs.getString("status"));
                String output = rs.getString("output");
                if (output != null) {
                    task.setOutput(output);
                }
                task.setCreatedAt(Instant.ofEpochMilli(rs.getLong("created_at")));

                long completedAt = rs.getLong("completed_at");
                if (completedAt > 0) {
                    task.setCompletedAt(Instant.ofEpochMilli(completedAt));
                }

                tasks.add(task);
            }

        } catch (Exception e) {
            log.severe("Failed to get recent tasks: " + e.getMessage());
        }

        return tasks;
    }
}