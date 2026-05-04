package lab.javelin.server;

public class Config {

    public int getPort() {
        String portStr = System.getenv("JAVELIN_PORT");
        if (portStr != null) {
            try {
                return Integer.parseInt(portStr);
            } catch (NumberFormatException e) {
                // Fall through to default
            }
        }
        return 7878; // Default port
    }

    public String getAuthToken() {
        String token = System.getenv("JAVELIN_AUTH_TOKEN");
        if (token == null || token.trim().isEmpty()) {
            // Generate a simple default for demo
            return "demo-token";
        }
        return token.trim();
    }

    public String getDatabasePath() {
        return System.getProperty("user.dir") + "/javelin-server.db";
    }
}