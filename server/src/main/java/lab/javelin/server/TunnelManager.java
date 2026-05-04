package lab.javelin.server;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TunnelManager {
    private static final Logger log = Logger.getLogger(TunnelManager.class.getName());

    private Process tunnelProcess;
    private String publicUrl;

    public CompletableFuture<String> createTunnel(int port) {
        return CompletableFuture.supplyAsync(() -> {
            // Try cloudflared first, then ngrok
            String url = tryCloudflared(port);
            if (url != null) {
                return url;
            }

            url = tryNgrok(port);
            if (url != null) {
                return url;
            }

            // Fallback to local network IP
            return getLocalNetworkUrl(port);
        });
    }

    private String tryCloudflared(int port) {
        try {
            log.info("Trying cloudflared tunnel...");

            ProcessBuilder pb = new ProcessBuilder("cloudflared", "tunnel", "--url", "http://localhost:" + port);
            pb.redirectErrorStream(true);
            tunnelProcess = pb.start();

            // Read output to find the URL
            BufferedReader reader = new BufferedReader(new InputStreamReader(tunnelProcess.getInputStream()));
            String line;
            Pattern urlPattern = Pattern.compile("https://[\\w-]+\\.trycloudflare\\.com");

            for (int i = 0; i < 30; i++) { // Wait max 30 seconds
                while ((line = reader.readLine()) != null) {
                    System.out.println("[cloudflared] " + line);

                    Matcher matcher = urlPattern.matcher(line);
                    if (matcher.find()) {
                        publicUrl = matcher.group();
                        log.info("Cloudflared tunnel created: " + publicUrl);
                        return publicUrl;
                    }
                }

                Thread.sleep(1000);
                if (!tunnelProcess.isAlive()) {
                    break;
                }
            }

        } catch (Exception e) {
            log.warning("Cloudflared failed: " + e.getMessage());
            if (tunnelProcess != null) {
                tunnelProcess.destroyForcibly();
            }
        }

        return null;
    }

    private String tryNgrok(int port) {
        try {
            log.info("Trying ngrok tunnel...");

            ProcessBuilder pb = new ProcessBuilder("ngrok", "http", String.valueOf(port));
            pb.redirectErrorStream(true);
            tunnelProcess = pb.start();

            // Wait a bit for ngrok to start
            Thread.sleep(3000);

            // Query ngrok API for tunnel info
            Process curlProcess = new ProcessBuilder("curl", "-s", "http://localhost:4040/api/tunnels").start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(curlProcess.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            // Parse JSON to find public URL (simple regex, not robust but works)
            Pattern urlPattern = Pattern.compile("\"public_url\":\"(https://[^\"]+)\"");
            Matcher matcher = urlPattern.matcher(response.toString());
            if (matcher.find()) {
                publicUrl = matcher.group(1);
                log.info("Ngrok tunnel created: " + publicUrl);
                return publicUrl;
            }

        } catch (Exception e) {
            log.warning("Ngrok failed: " + e.getMessage());
            if (tunnelProcess != null) {
                tunnelProcess.destroyForcibly();
            }
        }

        return null;
    }

    private String getLocalNetworkUrl(int port) {
        try {
            // Get local network IP
            ProcessBuilder pb = new ProcessBuilder("hostname", "-I");
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String ips = reader.readLine();

            if (ips != null && !ips.trim().isEmpty()) {
                String firstIp = ips.trim().split("\\s+")[0];
                if (!firstIp.startsWith("127.")) {
                    String url = "http://" + firstIp + ":" + port;
                    log.info("Local network URL: " + url);
                    return url;
                }
            }

        } catch (Exception e) {
            log.warning("Failed to get local network IP: " + e.getMessage());
        }

        return "http://localhost:" + port;
    }

    public void cleanup() {
        if (tunnelProcess != null && tunnelProcess.isAlive()) {
            log.info("Closing tunnel...");
            tunnelProcess.destroyForcibly();
        }
    }

    public String getPublicUrl() {
        return publicUrl;
    }
}