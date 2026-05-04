package lab.javelin.server.routes;

import io.javalin.Javalin;

public class WebRoutes {

    public void register(Javalin app) {
        // Serve the main web UI
        app.get("/", ctx -> ctx.redirect("/index.html"));

        // Health check
        app.get("/health", ctx -> ctx.result("OK"));
    }
}