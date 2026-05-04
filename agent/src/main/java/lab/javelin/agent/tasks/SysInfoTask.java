package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.net.NetworkInterface;
import java.util.*;
import java.util.stream.Collectors;

public class SysInfoTask implements TaskRunner {
    private final ObjectMapper objectMapper = new ObjectMapper();

    public String execute(JsonNode params) throws Exception {
        Map<String, Object> info = new LinkedHashMap<>();

        // Basic system info
        info.put("hostname", getHostname());
        info.put("os", System.getProperty("os.name"));
        info.put("osVersion", System.getProperty("os.version"));
        info.put("osArch", System.getProperty("os.arch"));
        info.put("user", System.getProperty("user.name"));
        info.put("userHome", System.getProperty("user.home"));

        // Java info
        info.put("javaVersion", System.getProperty("java.version"));
        info.put("javaVendor", System.getProperty("java.vendor"));
        info.put("javaVm", System.getProperty("java.vm.name"));

        // Runtime info
        Runtime runtime = Runtime.getRuntime();
        info.put("processors", runtime.availableProcessors());
        info.put("maxMemory", formatBytes(runtime.maxMemory()));
        info.put("totalMemory", formatBytes(runtime.totalMemory()));
        info.put("freeMemory", formatBytes(runtime.freeMemory()));

        // System uptime
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        info.put("loadAverage", osBean.getSystemLoadAverage());

        // Network interfaces
        info.put("networkInterfaces", getNetworkInterfaces());

        // Process info
        info.put("pid", ProcessHandle.current().pid());

        // Top processes (if available)
        try {
            List<Map<String, Object>> processes = ProcessHandle.allProcesses()
                    .limit(10)
                    .map(this::processToMap)
                    .collect(Collectors.toList());
            info.put("topProcesses", processes);
        } catch (Exception e) {
            info.put("topProcesses", "Error: " + e.getMessage());
        }

        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(info);
    }

    private String getHostname() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int z = (63 - Long.numberOfLeadingZeros(bytes)) / 10;
        return String.format("%.1f %sB", (double) bytes / (1L << (z * 10)), " KMGTPE".charAt(z));
    }

    private List<Map<String, String>> getNetworkInterfaces() {
        List<Map<String, String>> interfaces = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> nets = NetworkInterface.getNetworkInterfaces();
            while (nets.hasMoreElements()) {
                NetworkInterface netInt = nets.nextElement();
                if (netInt.isUp() && !netInt.isLoopback()) {
                    Map<String, String> iface = new HashMap<>();
                    iface.put("name", netInt.getName());
                    iface.put("displayName", netInt.getDisplayName());
                    iface.put("addresses", netInt.getInterfaceAddresses().stream()
                            .map(addr -> addr.getAddress().getHostAddress())
                            .collect(Collectors.joining(", ")));
                    interfaces.add(iface);
                }
            }
        } catch (Exception e) {
            // Ignore
        }
        return interfaces;
    }

    private Map<String, Object> processToMap(ProcessHandle process) {
        Map<String, Object> map = new HashMap<>();
        map.put("pid", process.pid());
        process.info().command().ifPresent(cmd -> map.put("command", cmd));
        process.info().user().ifPresent(user -> map.put("user", user));
        return map;
    }
}