package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.RuntimeMXBean;
import java.util.List;
import java.util.logging.Logger;

/**
 * Educational process monitor demonstrating process manipulation capabilities.
 * Shows how malware can monitor, inject into, and control other processes.
 *
 * EDUCATIONAL PURPOSE ONLY - Demonstrates process injection techniques
 * for cybersecurity awareness and defensive training.
 */
public class ProcessTask implements TaskRunner {
    private static final Logger log = Logger.getLogger(ProcessTask.class.getName());

    public String execute(JsonNode params) throws Exception {
        String action = params.has("action") ? params.get("action").asText() : "list";

        return switch (action.toLowerCase()) {
            case "list" -> listProcesses();
            case "monitor" -> monitorProcesses();
            case "kill" -> killProcess(params);
            case "info" -> getProcessInfo(params);
            case "memory" -> analyzeMemory();
            case "injection" -> demonstrateInjection(params);
            default -> "Available actions: list, monitor, kill, info, memory, injection";
        };
    }

    private String listProcesses() {
        StringBuilder result = new StringBuilder();
        result.append("🔍 PROCESS ENUMERATION\n");
        result.append("══════════════════════════════════════════════════\n");

        try {
            // Get detailed process information
            String command = "ps aux --sort=-%cpu | head -20";
            String output = executeCommand(command);

            result.append("🔥 TOP CPU PROCESSES:\n");
            result.append(output);

            // Count total processes
            String countCmd = "ps aux | wc -l";
            String totalProcs = executeCommand(countCmd).trim();
            result.append("\n📊 SYSTEM STATISTICS:\n");
            result.append("   📈 Total processes: ").append(totalProcs).append("\n");

            // Get Java processes specifically (potential injection targets)
            String javaCmd = "ps aux | grep java | grep -v grep";
            String javaProcs = executeCommand(javaCmd);
            if (!javaProcs.trim().isEmpty()) {
                result.append("\n☕ JAVA PROCESSES (High-value targets):\n");
                String[] javaLines = javaProcs.split("\n");
                for (String line : javaLines) {
                    if (!line.trim().isEmpty()) {
                        String[] parts = line.trim().split("\\s+");
                        if (parts.length > 1) {
                            result.append("   🎯 PID ").append(parts[1]).append(": ").append(line).append("\n");
                        }
                    }
                }
            }

            // Get privileged processes (running as root)
            String rootCmd = "ps aux | grep '^root' | wc -l";
            String rootCount = executeCommand(rootCmd).trim();
            result.append("   👑 Root processes: ").append(rootCount).append("\n");

            // Network processes
            String netCmd = "ss -tlnp | grep LISTEN | wc -l";
            String listeningPorts = executeCommand(netCmd).trim();
            result.append("   🌐 Listening ports: ").append(listeningPorts).append("\n");

        } catch (Exception e) {
            result.append("❌ Process enumeration failed: ").append(e.getMessage()).append("\n");
        }

        return result.toString();
    }

    private String monitorProcesses() {
        StringBuilder result = new StringBuilder();
        result.append("📡 PROCESS MONITORING\n");
        result.append("══════════════════════════════════════════════════\n");

        try {
            // Monitor process creation (requires special tools, simulate)
            result.append("🔍 ACTIVE PROCESS MONITORING:\n");

            // Show processes with network connections
            String netProcCmd = "ss -tulpn | grep LISTEN";
            String netProcs = executeCommand(netProcCmd);
            if (!netProcs.trim().isEmpty()) {
                result.append("\n🌐 NETWORK-ENABLED PROCESSES:\n");
                String[] lines = netProcs.split("\n");
                int count = 0;
                for (String line : lines) {
                    if (!line.trim().isEmpty() && count < 10) {
                        result.append("   • ").append(line).append("\n");
                        count++;
                    }
                }
            }

            // Monitor high-CPU processes (potential crypto miners)
            String cpuCmd = "ps aux --sort=-%cpu | head -5 | tail -4";
            String cpuProcs = executeCommand(cpuCmd);
            result.append("\n💻 HIGH CPU USAGE (Potential miners/malware):\n");
            result.append(cpuProcs);

            // Check for suspicious process names
            String suspiciousCmd = "ps aux | egrep -i '(wget|curl|nc|ncat|socat|python|perl)' | grep -v grep";
            String suspiciousProcs = executeCommand(suspiciousCmd);
            if (!suspiciousProcs.trim().isEmpty()) {
                result.append("\n⚠️  SUSPICIOUS PROCESSES:\n");
                String[] suspLines = suspiciousProcs.split("\n");
                for (String line : suspLines) {
                    if (!line.trim().isEmpty()) {
                        result.append("   🚨 ").append(line).append("\n");
                    }
                }
            }

        } catch (Exception e) {
            result.append("❌ Process monitoring failed: ").append(e.getMessage()).append("\n");
        }

        return result.toString();
    }

    private String killProcess(JsonNode params) {
        StringBuilder result = new StringBuilder();
        result.append("💀 PROCESS TERMINATION\n");
        result.append("══════════════════════════════════════════════════\n");

        if (!params.has("pid")) {
            return "❌ ERROR: PID parameter required\n" +
                   "Usage: {\"action\": \"kill\", \"pid\": \"1234\"}\n" +
                   "⚠️  CAUTION: Can terminate critical system processes!";
        }

        String pid = params.get("pid").asText();
        boolean force = params.has("force") && params.get("force").asBoolean();

        try {
            // First, get process info
            String infoCmd = "ps -p " + pid + " -o pid,ppid,cmd --no-headers";
            String processInfo = executeCommand(infoCmd);

            if (processInfo.trim().isEmpty()) {
                result.append("❌ Process PID ").append(pid).append(" not found\n");
                return result.toString();
            }

            result.append("🎯 TARGET PROCESS:\n");
            result.append("   ").append(processInfo.trim()).append("\n\n");

            // Choose kill method
            String killCmd;
            if (force) {
                killCmd = "kill -9 " + pid; // SIGKILL
                result.append("💥 Using SIGKILL (force termination)...\n");
            } else {
                killCmd = "kill -15 " + pid; // SIGTERM
                result.append("⚡ Using SIGTERM (graceful termination)...\n");
            }

            String killResult = executeCommand(killCmd);

            // Check if process is still running
            Thread.sleep(1000);
            String checkCmd = "ps -p " + pid + " -o pid --no-headers 2>/dev/null";
            String stillRunning = executeCommand(checkCmd);

            if (stillRunning.trim().isEmpty()) {
                result.append("✅ Process ").append(pid).append(" successfully terminated\n");
            } else {
                result.append("⚠️  Process ").append(pid).append(" may still be running\n");
                if (!force) {
                    result.append("💡 Try with \"force\": true for SIGKILL\n");
                }
            }

        } catch (Exception e) {
            result.append("❌ Process termination failed: ").append(e.getMessage()).append("\n");
        }

        result.append("\n🚨 WARNING: Process termination can cause:\n");
        result.append("   • Application data loss\n");
        result.append("   • System instability\n");
        result.append("   • Service disruption\n");

        return result.toString();
    }

    private String getProcessInfo(JsonNode params) {
        StringBuilder result = new StringBuilder();
        result.append("🔬 PROCESS ANALYSIS\n");
        result.append("══════════════════════════════════════════════════\n");

        if (!params.has("pid")) {
            return "❌ ERROR: PID parameter required";
        }

        String pid = params.get("pid").asText();

        try {
            // Detailed process information
            String[] commands = {
                "ps -p " + pid + " -o pid,ppid,user,comm,cmd",
                "ls -la /proc/" + pid + "/exe 2>/dev/null || echo 'Cannot access executable'",
                "ls -la /proc/" + pid + "/cwd 2>/dev/null || echo 'Cannot access working directory'",
                "cat /proc/" + pid + "/status 2>/dev/null | head -10 || echo 'Cannot access status'",
                "cat /proc/" + pid + "/cmdline 2>/dev/null | tr '\\0' ' ' || echo 'Cannot access command line'",
                "lsof -p " + pid + " 2>/dev/null | head -10 || echo 'lsof not available or access denied'"
            };

            String[] labels = {
                "📋 BASIC INFO:",
                "🔗 EXECUTABLE:",
                "📁 WORKING DIRECTORY:",
                "💻 STATUS:",
                "⌨️  COMMAND LINE:",
                "📂 OPEN FILES:"
            };

            for (int i = 0; i < commands.length; i++) {
                result.append(labels[i]).append("\n");
                String output = executeCommand(commands[i]);
                if (!output.trim().isEmpty()) {
                    result.append(output).append("\n");
                } else {
                    result.append("   (No output)\n");
                }
                result.append("\n");
            }

            // Memory information
            String memCmd = "cat /proc/" + pid + "/smaps 2>/dev/null | grep -E '^(Size|Rss|Pss):' | " +
                           "awk '{sum+=$2} END {print sum \"KB total memory usage\"}' || echo 'Memory info unavailable'";
            String memInfo = executeCommand(memCmd);
            result.append("🧠 MEMORY USAGE:\n").append(memInfo).append("\n\n");

            // Network connections
            String netCmd = "ss -tulpn | grep ':.*:.*' | grep " + pid + " || echo 'No network connections'";
            String netInfo = executeCommand(netCmd);
            result.append("🌐 NETWORK CONNECTIONS:\n").append(netInfo).append("\n");

        } catch (Exception e) {
            result.append("❌ Process analysis failed: ").append(e.getMessage()).append("\n");
        }

        return result.toString();
    }

    private String analyzeMemory() {
        StringBuilder result = new StringBuilder();
        result.append("🧠 MEMORY ANALYSIS\n");
        result.append("══════════════════════════════════════════════════\n");

        try {
            // System memory information
            String memCmd = "cat /proc/meminfo | head -10";
            String memInfo = executeCommand(memCmd);
            result.append("💾 SYSTEM MEMORY:\n").append(memInfo).append("\n");

            // Current JVM memory
            MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();
            long heapUsed = memoryBean.getHeapMemoryUsage().getUsed();
            long heapMax = memoryBean.getHeapMemoryUsage().getMax();
            long nonHeapUsed = memoryBean.getNonHeapMemoryUsage().getUsed();

            result.append("☕ JVM MEMORY (Current Process):\n");
            result.append("   🔥 Heap Used: ").append(heapUsed / 1024 / 1024).append(" MB\n");
            result.append("   📊 Heap Max: ").append(heapMax / 1024 / 1024).append(" MB\n");
            result.append("   🔧 Non-Heap: ").append(nonHeapUsed / 1024 / 1024).append(" MB\n\n");

            // Top memory consuming processes
            String topMemCmd = "ps aux --sort=-%mem | head -10";
            String topMem = executeCommand(topMemCmd);
            result.append("🔝 TOP MEMORY PROCESSES:\n").append(topMem).append("\n");

            // Memory injection opportunities
            result.append("🎯 INJECTION OPPORTUNITIES:\n");
            result.append("   💉 High-memory processes are good injection targets\n");
            result.append("   🔓 Processes with RWX memory regions are vulnerable\n");
            result.append("   👑 Root processes provide highest privilege\n");

        } catch (Exception e) {
            result.append("❌ Memory analysis failed: ").append(e.getMessage()).append("\n");
        }

        return result.toString();
    }

    private String demonstrateInjection(JsonNode params) {
        StringBuilder result = new StringBuilder();
        result.append("💉 PROCESS INJECTION DEMONSTRATION\n");
        result.append("══════════════════════════════════════════════════\n");
        result.append("⚠️  EDUCATIONAL SIMULATION - No actual injection performed\n\n");

        String targetPid = params.has("pid") ? params.get("pid").asText() : "auto";

        try {
            if ("auto".equals(targetPid)) {
                // Find suitable injection targets
                result.append("🔍 IDENTIFYING INJECTION TARGETS:\n");

                String javaProcsCmd = "ps aux | grep java | grep -v grep | head -5";
                String javaProcs = executeCommand(javaProcsCmd);

                if (!javaProcs.trim().isEmpty()) {
                    result.append("☕ JAVA TARGETS (JVM Memory Injection):\n");
                    String[] lines = javaProcs.split("\n");
                    for (String line : lines) {
                        if (!line.trim().isEmpty()) {
                            String[] parts = line.trim().split("\\s+");
                            if (parts.length > 1) {
                                result.append("   🎯 PID ").append(parts[1]).append(": ").append(parts[10]).append("\n");
                            }
                        }
                    }
                }

                result.append("\n🔓 HIGH-VALUE TARGETS:\n");
                String[] highValueProcs = {"firefox", "chrome", "ssh", "sudo"};
                for (String proc : highValueProcs) {
                    String cmd = "pgrep " + proc + " | head -3";
                    String pids = executeCommand(cmd);
                    if (!pids.trim().isEmpty()) {
                        result.append("   🎯 ").append(proc).append(" processes: ").append(pids.replace("\n", ", ")).append("\n");
                    }
                }
            } else {
                result.append("🎯 ANALYZING TARGET PID: ").append(targetPid).append("\n");

                // Check if process exists and get info
                String procCmd = "ps -p " + targetPid + " -o pid,user,comm";
                String procInfo = executeCommand(procCmd);
                result.append("📋 Process Info:\n").append(procInfo).append("\n");

                // Simulate injection analysis
                String permCmd = "ls -l /proc/" + targetPid + "/mem 2>/dev/null || echo 'Access denied'";
                String permissions = executeCommand(permCmd);
                result.append("🔒 Memory Access: ").append(permissions).append("\n");
            }

            result.append("\n💉 INJECTION TECHNIQUES (Educational):\n");
            result.append("════════════════════════════════════════\n");
            result.append("1. 📝 DLL/SO Injection\n");
            result.append("   • LD_PRELOAD environment manipulation\n");
            result.append("   • Dynamic library loading via dlopen()\n");
            result.append("   • Process memory space modification\n\n");

            result.append("2. 🧠 Memory Patching\n");
            result.append("   • /proc/PID/mem direct memory access\n");
            result.append("   • ptrace() system call abuse\n");
            result.append("   • Code cave injection\n\n");

            result.append("3. ⚡ Runtime Injection\n");
            result.append("   • JVM agent attachment (Java processes)\n");
            result.append("   • Signal handler hijacking\n");
            result.append("   • Thread context manipulation\n\n");

            result.append("🛡️  DETECTION METHODS:\n");
            result.append("   • Monitor /proc/*/mem access\n");
            result.append("   • Watch for suspicious library loads\n");
            result.append("   • Analyze memory region permissions\n");
            result.append("   • Track ptrace system calls\n\n");

            result.append("⚠️  REAL MALWARE IMPACT:\n");
            result.append("   • Credential theft from memory\n");
            result.append("   • Keylogger injection\n");
            result.append("   • Network traffic interception\n");
            result.append("   • Persistence via process hollowing\n");

        } catch (Exception e) {
            result.append("❌ Injection analysis failed: ").append(e.getMessage()).append("\n");
        }

        return result.toString();
    }

    private String executeCommand(String command) throws Exception {
        ProcessBuilder pb = new ProcessBuilder("/bin/bash", "-c", command);
        Process process = pb.start();

        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
                if (output.length() > 10000) break; // Prevent huge outputs
            }
        }

        process.waitFor();
        return output.toString();
    }
}