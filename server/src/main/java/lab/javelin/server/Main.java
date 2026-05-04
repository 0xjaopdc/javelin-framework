package lab.javelin.server;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import lab.javelin.server.routes.ApiRoutes;
import lab.javelin.server.routes.WebRoutes;
import lab.javelin.server.store.Store;

import java.util.logging.Logger;

public class Main {
    private static final Logger log = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        System.out.println("[javelin-lab] Starting server...");

        try {
            // Initialize config and database
            Config config = new Config();
            Store store = new Store();

            // Create Javalin app
            Javalin app = Javalin.create(javalinConfig -> {
                // Serve static files for web UI
                javalinConfig.staticFiles.add("/web", Location.CLASSPATH);

                // Enable CORS for mobile access
                javalinConfig.bundledPlugins.enableCors(cors -> {
                    cors.addRule(it -> it.reflectClientOrigin = true);
                });

                // Increase max request size for large screenshots (5MB)
                javalinConfig.http.maxRequestSize = 5 * 1024 * 1024L;

                // Disable banner
                javalinConfig.showJavalinBanner = false;
            });

            // Routes
            ApiRoutes apiRoutes = new ApiRoutes(config, store);
            WebRoutes webRoutes = new WebRoutes();

            apiRoutes.register(app);
            webRoutes.register(app);

            // Start server
            int port = config.getPort();
            app.start(port);

            log.info("Server started on http://0.0.0.0:" + port);

            // Auto-create public tunnel
            TunnelManager tunnelManager = new TunnelManager();
            System.out.println("\n🔄 Creating public tunnel...");

            tunnelManager.createTunnel(port).thenAccept(url -> {
                displayConnectionInfo(url, config.getAuthToken());
            }).exceptionally(throwable -> {
                log.severe("Failed to create tunnel: " + throwable.getMessage());
                displayConnectionInfo("http://localhost:" + port, config.getAuthToken());
                return null;
            });

            // Graceful shutdown
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                tunnelManager.cleanup();
                app.stop();
            }));

        } catch (Exception e) {
            log.severe("Server failed to start: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void displayConnectionInfo(String url, String token) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🎯 JAVELIN C2 SERVER READY");
        System.out.println("=".repeat(60));
        System.out.println("📱 Mobile Control Panel: " + url);
        System.out.println("🔑 Auth Token: " + token);
        System.out.println("=".repeat(60));
        System.out.println("📋 Agent Command:");
        System.out.println("JAVELIN_LAB_ACK=1 \\");
        System.out.println("JAVELIN_SERVER_URL=" + url + " \\");
        System.out.println("JAVELIN_AUTH_TOKEN=" + token + " \\");
        System.out.println("java -jar agent/build/libs/javelin-agent.jar");
        System.out.println("=".repeat(60));
        System.out.println("✅ Ready for mobile control!");
        System.out.println();
    }
}