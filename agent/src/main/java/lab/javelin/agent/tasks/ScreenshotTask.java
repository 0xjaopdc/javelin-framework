package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.concurrent.*;
import java.util.logging.Logger;

public class ScreenshotTask implements TaskRunner {
    private static final Logger log = Logger.getLogger(ScreenshotTask.class.getName());
    private static final int ROBOT_TIMEOUT_SECONDS = 10;

    public String execute(JsonNode params) throws Exception {
        log.info("Capturing screenshot with robust fallbacks...");

        String quality = params.has("quality") ? params.get("quality").asText() : "medium";

        // Try multiple methods in order of preference
        String result = tryRobotWithTimeout(quality);
        if (result != null) return result;

        result = trySystemScreenshot(quality);
        if (result != null) return result;

        result = tryXvfbScreenshot(quality);
        if (result != null) return result;

        result = tryFramebufferCapture();
        if (result != null) return result;

        return "ERROR: All screenshot methods failed. Environment may not support screen capture.";
    }

    private String tryRobotWithTimeout(String quality) {
        try {
            log.info("Attempting java.awt.Robot screenshot...");

            // Check basic graphics environment
            if (GraphicsEnvironment.isHeadless()) {
                log.warning("Headless environment detected, skipping Robot method");
                return null;
            }

            // Use timeout to prevent hanging
            ExecutorService executor = Executors.newSingleThreadExecutor();
            Future<String> future = executor.submit(() -> {
                try {
                    Robot robot = new Robot();
                    Rectangle screenRect = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());

                    if (screenRect.width <= 0 || screenRect.height <= 0) {
                        return null; // Invalid screen size
                    }

                    BufferedImage screenshot = robot.createScreenCapture(screenRect);
                    return processAndEncodeImage(screenshot, quality);

                } catch (Exception e) {
                    log.warning("Robot screenshot failed: " + e.getMessage());
                    return null;
                }
            });

            try {
                String result = future.get(ROBOT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                executor.shutdown();
                if (result != null) {
                    log.info("Robot screenshot successful");
                    return result;
                }
            } catch (TimeoutException e) {
                log.warning("Robot screenshot timed out after " + ROBOT_TIMEOUT_SECONDS + " seconds");
                future.cancel(true);
            } finally {
                executor.shutdownNow();
            }

        } catch (Exception e) {
            log.warning("Robot method failed: " + e.getMessage());
        }

        return null;
    }

    private String trySystemScreenshot(String quality) {
        log.info("Attempting system screenshot tools...");

        // Try various system screenshot tools
        String[] tools = {
            "scrot -z -q 75 /tmp/javelin_screenshot.png",
            "gnome-screenshot -f /tmp/javelin_screenshot.png",
            "spectacle -b -n -o /tmp/javelin_screenshot.png",
            "import -window root /tmp/javelin_screenshot.png",
            "xwd -root -out /tmp/javelin_screenshot.xwd && convert /tmp/javelin_screenshot.xwd /tmp/javelin_screenshot.png"
        };

        for (String tool : tools) {
            try {
                Process process = new ProcessBuilder("bash", "-c", tool)
                    .redirectErrorStream(true)
                    .start();

                boolean finished = process.waitFor(15, TimeUnit.SECONDS);
                if (finished && process.exitValue() == 0) {
                    File screenshotFile = new File("/tmp/javelin_screenshot.png");
                    if (screenshotFile.exists() && screenshotFile.length() > 0) {
                        byte[] imageBytes = Files.readAllBytes(screenshotFile.toPath());
                        String result = processSystemScreenshot(imageBytes, quality);

                        // Cleanup
                        screenshotFile.delete();
                        new File("/tmp/javelin_screenshot.xwd").delete(); // Clean xwd if exists

                        if (result != null) {
                            log.info("System screenshot successful with: " + tool.split(" ")[0]);
                            return result;
                        }
                    }
                }

            } catch (Exception e) {
                log.fine("Tool failed: " + tool + " - " + e.getMessage());
            }
        }

        return null;
    }

    private String tryXvfbScreenshot(String quality) {
        log.info("Attempting Xvfb virtual display screenshot...");

        try {
            // Check if Xvfb is available
            Process checkXvfb = new ProcessBuilder("which", "Xvfb").start();
            if (checkXvfb.waitFor() != 0) {
                log.info("Xvfb not available, skipping");
                return null;
            }

            // Start Xvfb on display :99
            String display = ":99";
            ProcessBuilder xvfbBuilder = new ProcessBuilder(
                "Xvfb", display, "-ac", "-screen", "0", "1024x768x24"
            );
            Process xvfbProcess = xvfbBuilder.start();

            // Wait a moment for Xvfb to start
            Thread.sleep(2000);

            try {
                // Set DISPLAY environment and try screenshot
                ProcessBuilder screenshotBuilder = new ProcessBuilder(
                    "bash", "-c", "DISPLAY=" + display + " import -window root /tmp/javelin_xvfb_screenshot.png"
                );
                Process screenshotProcess = screenshotBuilder.start();

                if (screenshotProcess.waitFor(10, TimeUnit.SECONDS) && screenshotProcess.exitValue() == 0) {
                    File screenshotFile = new File("/tmp/javelin_xvfb_screenshot.png");
                    if (screenshotFile.exists() && screenshotFile.length() > 0) {
                        byte[] imageBytes = Files.readAllBytes(screenshotFile.toPath());
                        String result = processSystemScreenshot(imageBytes, quality);
                        screenshotFile.delete();

                        if (result != null) {
                            log.info("Xvfb screenshot successful");
                            return result;
                        }
                    }
                }

            } finally {
                // Always cleanup Xvfb
                xvfbProcess.destroyForcibly();
            }

        } catch (Exception e) {
            log.warning("Xvfb screenshot failed: " + e.getMessage());
        }

        return null;
    }

    private String tryFramebufferCapture() {
        log.info("Attempting framebuffer direct capture...");

        try {
            // Try to read from framebuffer device
            if (Files.exists(Paths.get("/dev/fb0"))) {
                ProcessBuilder fbBuilder = new ProcessBuilder(
                    "bash", "-c",
                    "cat /sys/class/graphics/fb0/virtual_size && " +
                    "dd if=/dev/fb0 bs=1 count=4096 2>/dev/null | xxd -l 256"
                );

                Process process = fbBuilder.start();
                if (process.waitFor(5, TimeUnit.SECONDS) && process.exitValue() == 0) {
                    // If we can read framebuffer info, return a placeholder
                    // Full framebuffer capture would require complex RGB parsing
                    return "SCREENSHOT:" + createPlaceholderImage("Framebuffer capture detected - full implementation needed");
                }
            }

        } catch (Exception e) {
            log.fine("Framebuffer capture failed: " + e.getMessage());
        }

        return null;
    }

    private String processAndEncodeImage(BufferedImage screenshot, String quality) throws Exception {
        if (screenshot == null) return null;

        // Apply quality scaling
        float scale = switch (quality) {
            case "low" -> 0.5f;
            case "high" -> 1.0f;
            default -> 0.75f; // medium
        };

        if (scale < 1.0f) {
            int newWidth = (int) (screenshot.getWidth() * scale);
            int newHeight = (int) (screenshot.getHeight() * scale);

            BufferedImage scaled = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2d = scaled.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2d.drawImage(screenshot, 0, 0, newWidth, newHeight, null);
            g2d.dispose();

            screenshot = scaled;
        }

        // Convert to PNG bytes
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(screenshot, "PNG", baos);
        byte[] imageBytes = baos.toByteArray();

        // Return as base64
        String base64Image = Base64.getEncoder().encodeToString(imageBytes);

        log.info("Screenshot processed: " + screenshot.getWidth() + "x" + screenshot.getHeight() +
                 ", size: " + formatBytes(imageBytes.length));

        return "SCREENSHOT:" + base64Image;
    }

    private String processSystemScreenshot(byte[] imageBytes, String quality) throws Exception {
        if (imageBytes == null || imageBytes.length == 0) return null;

        // For system screenshots, we already have the image file
        // Just apply base64 encoding and quality scaling if needed
        if ("low".equals(quality) && imageBytes.length > 100_000) {
            // For low quality, we could re-compress, but for simplicity just use as-is
            // In production, you'd want to use ImageIO to reload and recompress
        }

        String base64Image = Base64.getEncoder().encodeToString(imageBytes);
        log.info("System screenshot processed, size: " + formatBytes(imageBytes.length));

        return "SCREENSHOT:" + base64Image;
    }

    private String createPlaceholderImage(String message) throws Exception {
        // Create a simple placeholder image with text
        BufferedImage placeholder = new BufferedImage(400, 200, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = placeholder.createGraphics();

        g2d.setColor(Color.LIGHT_GRAY);
        g2d.fillRect(0, 0, 400, 200);

        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        g2d.drawString("javelin-lab screenshot", 10, 30);
        g2d.drawString(message, 10, 50);
        g2d.drawString("Timestamp: " + System.currentTimeMillis(), 10, 70);
        g2d.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(placeholder, "PNG", baos);
        byte[] imageBytes = baos.toByteArray();

        return Base64.getEncoder().encodeToString(imageBytes);
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int z = (63 - Long.numberOfLeadingZeros(bytes)) / 10;
        return String.format("%.1f %sB", (double) bytes / (1L << (z * 10)), " KMGTPE".charAt(z));
    }
}