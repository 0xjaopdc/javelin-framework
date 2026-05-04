# 🏗️ System Architecture

> **Javelin C2 Framework Design & Components**  
> Comprehensive architectural documentation for educational cybersecurity research

## 🎯 Overview

Javelin is a modular Java-based Remote Access Trojan (RAT) framework designed for educational cybersecurity research. The architecture follows a traditional C2 (Command & Control) pattern with modern web technologies and mobile-first design principles.

### **Design Principles**
- **Educational Focus**: Built for learning and defensive research
- **Modern Java**: Leverages Java 21 features and ecosystem
- **Mobile-First**: Web interface optimized for mobile C2 operations
- **Modular Design**: Task-based execution with pluggable components
- **Security by Design**: Educational safeguards and controlled deployment

---

## 📊 High-Level Architecture

```mermaid
graph TB
    subgraph "Target Systems"
        A1[Agent 1<br/>Linux/Java]
        A2[Agent 2<br/>Windows/Java]
        A3[Agent N<br/>macOS/Java]
    end
    
    subgraph "C2 Infrastructure"
        C2[Javalin C2 Server<br/>Port 7878]
        DB[(SQLite Database<br/>Agents & Tasks)]
        WEB[Mobile Web UI<br/>Operator Interface]
    end
    
    subgraph "Operator Devices"
        MOB[📱 Mobile Browser]
        TAB[💻 Tablet/Desktop]
    end
    
    A1 -.->|HTTPS Beacon<br/>Every 5-7s| C2
    A2 -.->|Task Polling| C2
    A3 -.->|Result Submission| C2
    
    C2 <--> DB
    C2 <--> WEB
    
    MOB --> WEB
    TAB --> WEB
    
    style C2 fill:#2a2a2a,stroke:#00ff00,color:#00ff00
    style WEB fill:#1a1a1a,stroke:#00ff00,color:#00ff00
    style DB fill:#333,stroke:#888,color:#fff
```

### **Communication Flow**
1. **Agent Registration**: Agents register with C2 on startup
2. **Heartbeat Loop**: Continuous polling for tasks (5-7s intervals)
3. **Task Distribution**: C2 queues tasks for specific agents
4. **Execution & Results**: Agents execute tasks and submit results
5. **Operator Control**: Mobile web interface for real-time management

---

## 🤖 Agent Architecture

### **Agent Components**
```
agent/
├── Main.java                     # Bootstrap & Educational Guards
├── ClientLoop.java               # HTTP Communication Loop
├── Config.java                   # Configuration Management
└── tasks/
    ├── TaskDispatcher.java       # Central Task Router
    ├── TaskRunner.java          # Base Task Interface
    ├── SysInfoTask.java         # System Information
    ├── ShellTask.java           # Command Execution  
    ├── ShellSessionTask.java    # Persistent Sessions
    ├── FileTask.java            # File Operations
    ├── ScreenshotTask.java      # Desktop Capture
    ├── WebcamTask.java          # Camera Capture
    ├── ProcessTask.java         # Process Management
    ├── SudoTask.java            # Privilege Escalation
    ├── BrowserTask.java         # Browser Data Extraction
    ├── CredentialTask.java      # SSH/Config Harvesting
    └── PersistenceTask.java     # Backdoor Installation
```

### **Agent Lifecycle**

```mermaid
stateDiagram-v2
    [*] --> Bootstrap
    Bootstrap --> Guard_Check
    Guard_Check --> Exit: No JAVELIN_LAB_ACK
    Guard_Check --> Initialize: Educational Mode
    Initialize --> Register
    Register --> Beacon_Loop
    Beacon_Loop --> Poll_Tasks
    Poll_Tasks --> Execute_Tasks: Tasks Available
    Poll_Tasks --> Beacon_Loop: No Tasks
    Execute_Tasks --> Submit_Results
    Submit_Results --> Beacon_Loop
    Beacon_Loop --> [*]: Shutdown Signal
```

### **Educational Safeguards**
```java
// Required educational acknowledgment
if (!System.getenv().containsKey("JAVELIN_LAB_ACK")) {
    System.err.println("⚠️  EDUCATIONAL USE ONLY");
    System.err.println("Set JAVELIN_LAB_ACK=1 to acknowledge");
    System.exit(1);
}
```

### **HTTP Communication Pattern**
- **Protocol**: HTTP/HTTPS with JSON payloads
- **Authentication**: Bearer token in headers
- **User Agent**: Java-based identification
- **Jitter**: Randomized delays (0-2s) to avoid detection patterns
- **Retry Logic**: 3 attempts with exponential backoff

---

## 🖥️ C2 Server Architecture

### **Server Components**
```
server/
├── Main.java                     # Javalin Server Bootstrap
├── Config.java                   # Server Configuration
├── TunnelManager.java           # Ngrok/Tunnel Integration
├── routes/
│   ├── ApiRoutes.java           # REST API Endpoints
│   └── WebRoutes.java           # Static Content Serving
├── model/
│   ├── Bot.java                 # Agent Data Model
│   └── Task.java                # Task Data Model
├── store/
│   └── Store.java               # SQLite Data Persistence
└── resources/web/               # Mobile Web Interface
    ├── index.html               # SPA Entry Point
    ├── style.css                # Mobile-First CSS
    └── app.js                   # JavaScript Client
```

### **Javalin Web Framework**
```java
// Lightweight HTTP server with routing
Javalin app = Javalin.create(config -> {
    config.staticFiles.add("/web");              // Static content
    config.enableCorsForAllOrigins();            // Mobile browser support
}).start(port);

// Route registration
apiRoutes.register(app);    // /api/* endpoints
webRoutes.register(app);    // Static file serving
```

### **Data Persistence Layer**
```sql
-- SQLite Schema (simple, file-based)
CREATE TABLE bots (
    id TEXT PRIMARY KEY,
    os TEXT,
    java_version TEXT,
    user_name TEXT,
    last_seen TIMESTAMP,
    created_at TIMESTAMP
);

CREATE TABLE tasks (
    id TEXT PRIMARY KEY,
    bot_id TEXT,
    type TEXT,
    params TEXT,           -- JSON blob
    status TEXT,           -- pending, success, error
    output TEXT,
    created_at TIMESTAMP,
    completed_at TIMESTAMP,
    FOREIGN KEY (bot_id) REFERENCES bots(id)
);
```

### **Real-Time Task Management**
- **Task Queue**: In-memory + SQLite persistence
- **Agent Tracking**: Connection status with timeout detection
- **Result Processing**: Asynchronous task completion
- **Web Interface**: Real-time updates via polling (future: WebSockets)

---

## 📱 Mobile Web Interface

### **Mobile-First Design Philosophy**
The web interface prioritizes mobile devices for field operations, following modern mobile UI patterns:

#### **Layout Stack Architecture**
```
┌─────────────────────────┐
│      📱 Header Bar       │  ← Agent Status & Navigation
├─────────────────────────┤
│                         │
│     Terminal Output     │  ← Primary Content (70% height)
│     (Scrollable)        │
│                         │
├─────────────────────────┤
│   [Input] [Send Button] │  ← Command Interface
├─────────────────────────┤
│ [📊] [📸] [📂] [⚙️]    │  ← Bottom Action Bar
└─────────────────────────┘
```

#### **Component Hierarchy**
```javascript
// Main application state
const app = {
    agents: [],              // Connected agents
    selectedAgent: null,     // Current target
    terminal: [],           // Command history
    modals: {               // Overlay interfaces
        agentSelector: Modal,
        fileExplorer: Modal,
        imageViewer: Modal,
        settings: Modal
    }
};
```

### **Responsive Design Strategy**
```css
/* Mobile-first CSS with progressive enhancement */
:root {
    --touch-target: 44px;           /* Minimum touch size */
    --font-size-mobile: 16px;       /* Legible text size */
}

/* Base: Mobile (375px+) */
.terminal-output {
    font-size: 14px;
    line-height: 1.3;
}

/* Tablet Enhancement (768px+) */
@media (min-width: 768px) {
    .terminal-output {
        font-size: 15px;
        padding: 20px;
    }
}

/* Desktop Enhancement (1024px+) */
@media (min-width: 1024px) {
    .terminal-output {
        font-size: 16px;
        line-height: 1.4;
    }
}
```

### **Comprehensive Attack Interface**

The mobile interface provides complete access to all 11 task types through an intuitive categorized system:

#### **Settings Panel Architecture**
```javascript
const attackModules = {
    privilegeEscalation: {
        sudoHijack: 'PATH-based credential interception',
        passwordExploit: 'Stored credential exploitation',
        captureViewer: 'Real-time credential monitoring'
    },
    credentialHarvesting: {
        sshKeys: 'Private key extraction and analysis',
        awsCredentials: 'Cloud service token collection',
        gitConfigs: 'Repository access configuration theft',
        harvestAll: 'Comprehensive credential sweep'
    },
    browserExploitation: {
        passwordDatabases: 'Chrome/Firefox credential extraction',
        cookieHijacking: 'Session authentication theft',
        browsingHistory: 'Reconnaissance via browsing patterns',
        completeProfile: 'Full browser data exfiltration'
    },
    persistenceBackdoors: {
        cronJobs: 'Scheduled task-based persistence',
        systemdServices: 'Boot-time service installation',
        shellProfiles: 'User environment manipulation',
        methodEnumeration: 'Available persistence techniques'
    },
    processManipulation: {
        enumeration: 'Running process analysis',
        injection: 'Code injection capabilities'
    },
    surveillance: {
        desktopCapture: 'Real-time screen monitoring',
        webcamAccess: 'Physical environment surveillance'
    }
};
```

#### **Task-to-Interface Mapping**
| Task Type | Interface Access | Mobile Interaction |
|-----------|------------------|-------------------|
| `sysinfo` | 📊 Quick Action Button | Instant execution with formatted display |
| `screenshot` | 📸 Quick Action + 📷 Settings | Full-screen mobile viewer with zoom |
| `file` | 📂 File Browser Modal | Touch-friendly file navigation |
| `shell` / `shell_session` | Terminal + 💻 Session Controls | Persistent shell with touch input |
| `sudo` | 🔐 Privilege Escalation Panel | Hijack installation and credential viewing |
| `credential` | 🔑 Credential Harvesting Panel | Categorized credential collection |
| `browser` | 🌐 Browser Data Panel | Complete browser exploitation suite |
| `persistence` | 🎯 Persistence Tools Panel | Backdoor installation and management |
| `process` | ⚙️ Process Control Panel | Process enumeration and manipulation |
| `webcam` | 📷 Camera Control Panel | Surveillance operations |

### **Touch Interaction Patterns**
- **Tap**: Primary action (send command, select agent, execute attack)
- **Long Press**: Context menu (copy output, clear terminal)
- **Swipe Down**: Pull-to-refresh agent status
- **Swipe Up**: Dismiss modals and panels
- **Pinch/Zoom**: Image viewer for screenshots and webcam captures

---

## 🔧 Task Execution Framework

### **Modular Task Architecture**
```java
// Base interface for all tasks
public interface TaskRunner {
    String execute(JsonNode params) throws Exception;
}

// Task dispatcher pattern
public String execute(String taskType, JsonNode params) {
    TaskRunner task = switch (taskType) {
        case "sysinfo" -> new SysInfoTask();
        case "shell" -> new ShellTask();
        case "screenshot" -> new ScreenshotTask();
        // ... additional task types
        default -> null;
    };
    
    return task != null ? task.execute(params) : "Unknown task";
}
```

### **Task Categories & Capabilities**

#### **Information Gathering**
```java
// System reconnaissance
SysInfoTask: {
    - Hostname, OS version, Java version
    - Network interface enumeration
    - User context and privileges
    - Working directory and environment
}

ProcessTask: {
    - Running process enumeration
    - Process tree analysis
    - Resource usage monitoring
    - Process termination
}
```

#### **Command Execution**
```java
// Direct command execution
ShellTask: {
    - Single command execution
    - Output capture with error handling
    - Exit code reporting
    - Timeout management (30s default)
}

// Persistent shell sessions
ShellSessionTask: {
    - Session lifecycle management
    - Command history and state
    - Working directory persistence
    - Multi-command workflows
}
```

#### **File System Operations**
```java
FileTask: {
    actions: ["read", "write", "list", "delete"],
    - Remote file access and manipulation
    - Directory traversal
    - Binary file handling (Base64)
    - Permission-aware operations
}
```

#### **Surveillance Capabilities**
```java
ScreenshotTask: {
    - Desktop capture via multiple methods
    - PNG encoding with Base64 transport
    - Multi-monitor support
    - Headless environment detection
}

WebcamTask: {
    - Camera device enumeration
    - Photo capture via native tools
    - JPEG compression and encoding
    - Device availability checking
}
```

#### **Credential Harvesting**
```java
SudoTask: {
    - PATH manipulation for sudo hijacking
    - Password interception and storage
    - Privilege escalation automation
    - Fake sudo binary deployment
}

BrowserTask: {
    browsers: ["chrome", "firefox"],
    data_types: ["passwords", "cookies", "history"],
    - SQLite database extraction
    - Credential decryption (basic)
    - Browsing history analysis
}

CredentialTask: {
    targets: ["ssh_keys", "config_files"],
    - SSH private key collection
    - Configuration file harvesting
    - Hidden file discovery
}
```

#### **Persistence Mechanisms**
```java
PersistenceTask: {
    methods: ["cron", "systemd", "bashrc"],
    - Scheduled task installation
    - Service creation and management
    - User profile modification
    - Boot-time execution setup
}
```

### **Error Handling & Logging**
```java
// Centralized error handling
try {
    return task.execute(params);
} catch (Exception e) {
    log.severe("Task execution failed: " + e.getMessage());
    return "ERROR: " + e.getMessage();
}
```

---

## 🌐 Network Communication

### **HTTP Protocol Details**
- **Request Method**: POST for data submission, GET for polling
- **Content Type**: `application/json` for all payloads
- **Encoding**: UTF-8 for text, Base64 for binary data
- **Compression**: None (educational simplicity)

### **Beacon Timing & Jitter**
```java
// Randomized beacon interval to avoid detection
private int getBeaconInterval() {
    return BASE_INTERVAL + random.nextInt(JITTER_RANGE);
    // BASE_INTERVAL = 5000ms, JITTER_RANGE = 2000ms
    // Results in 5-7 second intervals
}
```

### **Connection Health Monitoring**
- **Agent Status**: Online (< 30s), Recent (< 5m), Offline (> 5m)
- **Retry Logic**: Exponential backoff for failed requests
- **Timeout Handling**: 30s request timeout, 3 retry attempts

### **Security Considerations**
```java
// Basic HTTPS support via reverse proxy
// Direct TLS implementation not included (educational scope)
app.attribute("server.ssl.enabled", false);

// Token-based authentication
private void authenticateRequest(Context ctx) {
    String token = extractBearerToken(ctx);
    if (!config.getAuthToken().equals(token)) {
        ctx.status(401).result("Unauthorized");
    }
}
```

---

## 🔒 Security Architecture

### **Educational Safeguards**
- **Environment Variable Guard**: Requires explicit acknowledgment
- **Warning Messages**: Clear educational purpose notifications
- **Limited Scope**: Designed for controlled environments
- **Source Transparency**: Open-source for security review

### **Attack Surface Analysis**
```mermaid
graph LR
    subgraph "Attack Vectors"
        AV1[Network Traffic<br/>Analysis]
        AV2[Process<br/>Detection]
        AV3[File System<br/>Artifacts]
        AV4[Behavioral<br/>Patterns]
    end
    
    subgraph "Detection Points"
        DP1[HTTP Beaconing<br/>Pattern]
        DP2[Java Process<br/>with Network]
        DP3[Fake sudo<br/>in /tmp]
        DP4[Cron Job<br/>Installation]
    end
    
    subgraph "Mitigations"
        M1[Traffic Analysis<br/>Tools]
        M2[Process<br/>Monitoring]
        M3[File Integrity<br/>Monitoring]
        M4[Behavioral<br/>Analytics]
    end
    
    AV1 --> DP1 --> M1
    AV2 --> DP2 --> M2
    AV3 --> DP3 --> M3
    AV4 --> DP4 --> M4
```

### **Defensive Considerations**
- **Network Indicators**: Predictable HTTP user-agent strings
- **Host Indicators**: Java processes with network connections
- **File Artifacts**: Temporary files in `/tmp`, modified cron jobs
- **Behavioral Signatures**: Credential harvesting attempts

---

## 📈 Performance & Scalability

### **Single-Server Limitations**
- **Concurrent Agents**: ~100 agents (SQLite bottleneck)
- **Task Queue**: In-memory with SQLite persistence
- **File Storage**: Local filesystem for screenshots/files
- **Web Clients**: Multiple simultaneous mobile connections

### **Educational Deployment Model**
```
Typical Lab Setup:
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Kali Linux    │    │   Ubuntu VM     │    │  Windows VM     │
│   (C2 Server)   │    │   (Target 1)    │    │   (Target 2)    │
│                 │    │                 │    │                 │
│ Javelin Server  │◄───┤ Java Agent      │    │ Java Agent      │
│ Mobile Web UI   │    │                 │    │                 │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         ▲
         │
    📱 Operator
    (Mobile Browser)
```

### **Memory & Resource Usage**
- **Agent**: ~50MB JVM heap, minimal CPU
- **Server**: ~100MB heap + SQLite, moderate CPU
- **Network**: ~1KB/beacon, variable for tasks/results

---

## 🔮 Future Architecture Considerations

### **Scalability Enhancements**
- **Database**: PostgreSQL for multi-agent deployments
- **Message Queue**: Redis/RabbitMQ for task distribution
- **Load Balancing**: Multiple C2 servers with shared state
- **Real-Time**: WebSocket connections for live updates

### **Security Improvements**
- **TLS**: Built-in HTTPS with certificate management
- **Crypto**: End-to-end encryption for task payloads
- **Authentication**: Multi-factor authentication for operators
- **Audit**: Comprehensive logging and audit trails

### **Feature Extensions**
- **Plugin System**: Dynamic task loading without recompilation
- **Collaborative**: Multi-operator support with role permissions
- **Intelligence**: Automated response and playbook execution
- **Integration**: SIEM/SOAR platform connectors for blue team

---

*For implementation details and development guides, see [Development Guide](DEVELOPMENT.md) and [API Reference](API.md).*