package lab.javelin.agent;

import java.util.logging.Logger;

public class Main {
    private static final Logger log = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        // Educational safeguard - require explicit acknowledgment
        String labAck = System.getenv("JAVELIN_LAB_ACK");
        if (!"1".equals(labAck)) {
            System.out.println();
            System.out.println("┌─ javelin-lab educational agent ─────────────────┐");
            System.out.println("│                                                  │");
            System.out.println("│  This is educational remote monitoring software. │");
            System.out.println("│  Only run on systems you own.                   │");
            System.out.println("│                                                  │");
            System.out.println("│  To proceed: JAVELIN_LAB_ACK=1                   │");
            System.out.println("│                                                  │");
            System.out.println("│  See: github.com/<user>/javelin                 │");
            System.out.println("└──────────────────────────────────────────────────┘");
            System.out.println();
            System.exit(1);
        }

        System.out.println("[javelin-lab] Starting educational monitoring agent...");

        try {
            Config config = new Config();
            log.info("Agent starting with server: " + config.getServerUrl());

            ClientLoop client = new ClientLoop(config);
            client.start();

        } catch (Exception e) {
            log.severe("Agent failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}