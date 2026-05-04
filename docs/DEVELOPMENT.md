# 👩‍💻 Development Guide

> **Contributing to Javelin Educational Framework**  
> Comprehensive guide for developers extending cybersecurity education capabilities

## 🚀 Getting Started

The Javelin framework welcomes contributions that enhance its **educational value** for cybersecurity training. This guide covers development setup, architecture understanding, and contribution workflows.

### **Educational Focus**
All contributions must maintain the framework's educational mission:
- **Defensive Learning**: Help security professionals understand attack techniques
- **Detection Development**: Enable blue team training and signature creation
- **Ethical Use**: Support authorized security research and training only

---

## 🛠️ Development Environment Setup

### **Prerequisites**
```bash
# Required tools
- Java 21+ (OpenJDK recommended)
- Gradle 8.x (or use included wrapper)
- Git for version control
- IDE with Java support (IntelliJ IDEA, VS Code, Eclipse)

# Optional but recommended  
- Docker for containerized testing
- Node.js for frontend development tools
- Kali Linux or security-focused distribution
```

### **Project Structure**
```
javelin/
├── build.gradle.kts              # Root build configuration
├── settings.gradle.kts           # Multi-project setup
├── gradle/libs.versions.toml     # Dependency version catalog
├── gradle.properties             # Gradle configuration
├── README.md                     # Project overview
├── LICENSE                       # MIT + Educational Use
├── ETHICS.md                     # Ethical use guidelines
├── docs/                         # Documentation
│   ├── API.md                   # REST API reference
│   ├── ARCHITECTURE.md          # System design
│   ├── TASKS.md                 # Task implementation guide
│   ├── DEPLOYMENT.md            # Deployment strategies
│   ├── DEVELOPMENT.md           # This file
│   └── DETECTION.md             # Security signatures
│
├── agent/                        # Agent (target-side) module
│   ├── build.gradle.kts         # Agent build config
│   └── src/main/java/lab/javelin/agent/
│       ├── Main.java            # Agent bootstrap
│       ├── ClientLoop.java      # HTTP communication
│       ├── Config.java          # Configuration
│       └── tasks/               # Task implementations
│           ├── TaskDispatcher.java
│           ├── SysInfoTask.java
│           ├── ShellTask.java
│           └── ...              # 11 total task types
│
└── server/                       # C2 Server module  
    ├── build.gradle.kts         # Server build config
    ├── src/main/java/lab/javelin/server/
    │   ├── Main.java            # Javalin server
    │   ├── Config.java          # Server configuration
    │   ├── routes/              # HTTP endpoints
    │   │   ├── ApiRoutes.java   # REST API
    │   │   └── WebRoutes.java   # Static content
    │   ├── model/               # Data models
    │   │   ├── Bot.java         # Agent representation
    │   │   └── Task.java        # Task data structure
    │   └── store/               # Data persistence
    │       └── Store.java       # SQLite operations
    │
    └── src/main/resources/web/   # Mobile web interface
        ├── index.html           # SPA entry point
        ├── style.css            # Mobile-first CSS  
        └── app.js               # JavaScript client
```

### **Initial Setup**
```bash
# Clone the repository
git clone https://github.com/your-org/javelin.git
cd javelin

# Verify Java version
java --version  # Should be 21+

# Build all modules
./gradlew build

# Run tests
./gradlew test

# Create fat JARs for distribution
./gradlew shadowJar

# Start development server
export JAVELIN_LAB_ACK=1
java -jar server/build/libs/javelin-server.jar
```

### **IDE Configuration**

#### **IntelliJ IDEA**
```bash
# Import as Gradle project
File -> Open -> Select javelin directory

# Configure Java 21
File -> Project Structure -> Project SDK -> Add JDK -> Select Java 21

# Enable annotation processing
File -> Settings -> Build -> Compiler -> Annotation Processors -> Enable

# Recommended plugins:
- Gradle
- SpotBugs
- SonarLint
- Markdown
```

#### **VS Code**
```json
// .vscode/settings.json
{
  "java.configuration.runtimes": [
    {
      "name": "JavaSE-21",
      "path": "/usr/lib/jvm/java-21-openjdk-amd64"
    }
  ],
  "java.compile.nullAnalysis.mode": "automatic",
  "java.format.settings.profile": "GoogleStyle",
  "java.signatureHelp.enabled": true
}
```

**Required Extensions**:
- Extension Pack for Java
- Gradle for Java
- Thunder Client (API testing)

---

## 🏗️ Architecture Deep Dive

### **Multi-Module Gradle Build**
```kotlin
// settings.gradle.kts
rootProject.name = "javelin"
include("agent", "server")

// Root build.gradle.kts  
plugins {
    java
    id("com.github.johnrengelman.shadow") version "8.1.1" apply false
    id("com.diffplug.spotless") version "6.25.0" apply false
}

allprojects {
    group = "lab.javelin"
    version = "1.0.0"
    
    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "com.diffplug.spotless")
    
    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
    }
    
    // Common dependencies and configuration
}
```

### **Dependency Management**
```toml
# gradle/libs.versions.toml
[versions]
javalin = "6.1.3"
jackson = "2.16.1"
sqlite = "3.45.1.0"
junit = "5.10.1"
mockito = "5.8.0"

[libraries]
javalin = { module = "io.javalin:javalin", version.ref = "javalin" }
jackson-databind = { module = "com.fasterxml.jackson.core:jackson-databind", version.ref = "jackson" }
sqlite = { module = "org.xerial:sqlite-jdbc", version.ref = "sqlite" }

junit-jupiter = { module = "org.junit.jupiter:junit-jupiter", version.ref = "junit" }
mockito-core = { module = "org.mockito:mockito-core", version.ref = "mockito" }
mockito-junit-jupiter = { module = "org.mockito:mockito-junit-jupiter", version.ref = "mockito" }

[bundles]
jackson = ["jackson-databind", "jackson-core", "jackson-annotations"]
testing = ["junit-jupiter", "mockito-core", "mockito-junit-jupiter"]
```

### **Code Quality Tools**
```kotlin
// build.gradle.kts - Quality configuration
spotless {
    java {
        target("src/**/*.java")
        googleJavaFormat().aosp()
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}

// Enable strict compilation
tasks.withType<JavaCompile> {
    options.compilerArgs.addAll(listOf(
        "-Xlint:all",
        "-Xlint:-processing",
        "-Werror"
    ))
}
```

---

## 🎯 Adding New Task Types

### **Task Implementation Pattern**
All agent tasks follow a consistent interface pattern for maintainability and educational clarity.

#### **1. Create Task Class**
```java
// agent/src/main/java/lab/javelin/agent/tasks/ExampleTask.java
package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.logging.Logger;

/**
 * Example task for educational cybersecurity demonstrations.
 * 
 * Educational Purpose:
 * - Demonstrates [specific technique]
 * - Shows [attack vector] 
 * - Helps understand [defensive consideration]
 */
public class ExampleTask implements TaskRunner {
    private static final Logger log = Logger.getLogger(ExampleTask.class.getName());
    
    @Override
    public String execute(JsonNode params) {
        try {
            // Educational safeguard check
            if (!isEducationalEnvironment()) {
                return "ERROR: Educational use only";
            }
            
            // Extract parameters
            String action = params.get("action").asText();
            String target = params.get("target").asText();
            
            // Validate parameters
            if (action == null || target == null) {
                return "ERROR: Missing required parameters: action, target";
            }
            
            // Execute educational task
            return switch (action) {
                case "demonstrate" -> demonstrateAttackTechnique(target);
                case "analyze" -> analyzeTargetSystem(target);
                default -> "ERROR: Unknown action: " + action;
            };
            
        } catch (Exception e) {
            log.severe("Example task execution failed: " + e.getMessage());
            return "ERROR: " + e.getMessage();
        }
    }
    
    private boolean isEducationalEnvironment() {
        // Check for educational safeguards
        return System.getenv("JAVELIN_LAB_ACK") != null;
    }
    
    private String demonstrateAttackTechnique(String target) {
        // Implementation with educational focus
        return "Demonstrated technique on " + target + " (educational mode)";
    }
    
    private String analyzeTargetSystem(String target) {
        // Analysis implementation
        return "System analysis complete for " + target;
    }
}
```

#### **2. Register in TaskDispatcher**
```java
// agent/src/main/java/lab/javelin/agent/tasks/TaskDispatcher.java
public String execute(String taskType, JsonNode params) {
    try {
        TaskRunner task = switch (taskType) {
            case "sysinfo" -> new SysInfoTask();
            case "shell" -> new ShellTask();
            // ... existing tasks
            case "example" -> new ExampleTask();  // Add new task
            default -> {
                log.warning("Unknown task type: " + taskType);
                yield null;
            }
        };
        
        // ... rest of method unchanged
    }
}
```

#### **3. Add Unit Tests**
```java
// agent/src/test/java/lab/javelin/agent/tasks/ExampleTaskTest.java
package lab.javelin.agent.tasks;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExampleTaskTest {
    private ExampleTask task;
    private ObjectMapper mapper;
    
    @BeforeEach
    void setUp() {
        task = new ExampleTask();
        mapper = new ObjectMapper();
        
        // Set educational environment
        System.setProperty("JAVELIN_LAB_ACK", "1");
    }
    
    @Test
    void testValidExecution() throws Exception {
        JsonNode params = mapper.createObjectNode()
            .put("action", "demonstrate")
            .put("target", "test-system");
            
        String result = task.execute(params);
        
        assertNotNull(result);
        assertFalse(result.startsWith("ERROR:"));
        assertTrue(result.contains("educational mode"));
    }
    
    @Test
    void testMissingParameters() throws Exception {
        JsonNode params = mapper.createObjectNode()
            .put("action", "demonstrate");
            // Missing target parameter
            
        String result = task.execute(params);
        
        assertTrue(result.startsWith("ERROR: Missing required parameters"));
    }
    
    @Test
    void testEducationalSafeguard() throws Exception {
        // Remove educational environment
        System.clearProperty("JAVELIN_LAB_ACK");
        
        JsonNode params = mapper.createObjectNode()
            .put("action", "demonstrate")
            .put("target", "test-system");
            
        String result = task.execute(params);
        
        assertEquals("ERROR: Educational use only", result);
    }
}
```

#### **4. Update Documentation**
Add your new task to `docs/TASKS.md`:

```markdown
### **`example` - Example Attack Technique**

**Educational Purpose**: Demonstrate [specific educational objective].

#### **Parameters**
```json
{
  "action": "demonstrate|analyze",   // Required: action type
  "target": "system-identifier"     // Required: target system
}
```

#### **Example Usage**
```json
{
  "action": "demonstrate",
  "target": "/path/to/target"
}
```

**Output**: Description of expected output format

#### **Educational Value**
- **Red Team**: Learning objective for attackers
- **Blue Team**: Detection opportunities
- **Incident Response**: Forensic artifacts to look for
```

---

## 🖥️ Frontend Development

### **Mobile-First Web Interface**
The web interface uses vanilla JavaScript with a mobile-first approach for maximum compatibility.

#### **Technology Stack**
- **HTML5**: Semantic markup for accessibility
- **CSS3**: Mobile-first responsive design with CSS Grid/Flexbox
- **Vanilla JavaScript**: No frameworks for educational simplicity
- **REST API**: JSON communication with C2 server

#### **Adding New UI Features**
```javascript
// server/src/main/resources/web/app.js

// Follow the existing app object pattern
const app = {
    // State management
    state: {
        agents: [],
        selectedAgent: null,
        terminal: []
    },
    
    // Initialize new feature
    initNewFeature() {
        // Setup event listeners
        document.getElementById('new-feature-btn')
                .addEventListener('click', this.handleNewFeature.bind(this));
    },
    
    // Handle user interactions
    async handleNewFeature() {
        try {
            // Show loading state
            this.showLoading('Processing new feature...');
            
            // Make API call
            const response = await fetch('/api/new-endpoint', {
                method: 'POST',
                headers: {
                    'Authorization': `Bearer ${this.authToken}`,
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    action: 'new-action',
                    params: {}
                })
            });
            
            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }
            
            const data = await response.json();
            this.handleNewFeatureResponse(data);
            
        } catch (error) {
            console.error('New feature error:', error);
            this.showError('Feature failed: ' + error.message);
        } finally {
            this.hideLoading();
        }
    },
    
    // Handle API responses
    handleNewFeatureResponse(data) {
        // Update UI with response data
        this.updateTerminal(`New feature result: ${data.output}`);
        
        // Show success feedback
        this.showSuccess('Feature completed successfully');
    }
};
```

#### **CSS Guidelines**
```css
/* Follow mobile-first approach */
.new-feature-container {
    /* Mobile base styles (375px+) */
    padding: 16px;
    font-size: 14px;
}

/* Progressive enhancement for larger screens */
@media (min-width: 768px) {
    .new-feature-container {
        padding: 20px;
        font-size: 15px;
    }
}

@media (min-width: 1024px) {
    .new-feature-container {
        padding: 24px;
        font-size: 16px;
    }
}

/* Maintain touch-friendly targets */
.new-feature-btn {
    min-height: 44px;  /* Minimum touch target */
    min-width: 44px;
    padding: 12px 16px;
    border-radius: 8px;
}

/* Use CSS custom properties for consistency */
.new-feature-panel {
    background: var(--bg-secondary);
    border: 1px solid var(--border-color);
    color: var(--text-primary);
}
```

---

## 🔧 Backend Development

### **Adding New API Endpoints**
```java
// server/src/main/java/lab/javelin/server/routes/ApiRoutes.java

public void register(Javalin app) {
    // Existing endpoints...
    
    // Add new educational endpoint
    app.post("/api/educational-feature", this::handleEducationalFeature);
}

private void handleEducationalFeature(Context ctx) {
    try {
        // Parse request
        JsonNode body = objectMapper.readTree(ctx.body());
        String action = body.get("action").asText();
        
        // Validate educational context
        if (!isEducationalRequest(ctx)) {
            ctx.status(403).result("Educational use only");
            return;
        }
        
        // Process request based on action
        String result = switch (action) {
            case "demonstrate" -> demonstrateFeature(body);
            case "analyze" -> analyzeFeature(body);
            default -> "Unknown action: " + action;
        };
        
        // Return response
        ctx.json(Map.of(
            "status", "success",
            "result", result
        ));
        
        // Log for educational tracking
        log.info("Educational feature executed: " + action);
        
    } catch (Exception e) {
        log.severe("Educational feature failed: " + e.getMessage());
        ctx.status(500).result("Internal error: " + e.getMessage());
    }
}

private boolean isEducationalRequest(Context ctx) {
    // Verify educational safeguards
    return System.getenv("JAVELIN_LAB_ACK") != null;
}
```

### **Database Schema Evolution**
```java
// server/src/main/java/lab/javelin/server/store/Store.java

// Add new table for educational tracking
private void initializeEducationalSchema() {
    String createEducationalTable = """
        CREATE TABLE IF NOT EXISTS educational_sessions (
            id TEXT PRIMARY KEY,
            instructor TEXT NOT NULL,
            class_name TEXT NOT NULL,
            session_start TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
            session_end TIMESTAMP,
            agents_count INTEGER DEFAULT 0,
            exercises_completed TEXT,  -- JSON array
            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
    """;
    
    executeUpdate(createEducationalTable);
}

// Add educational session tracking methods
public void startEducationalSession(String instructor, String className) {
    String sql = """
        INSERT INTO educational_sessions (id, instructor, class_name)
        VALUES (?, ?, ?)
    """;
    
    String sessionId = UUID.randomUUID().toString();
    executeUpdate(sql, sessionId, instructor, className);
    log.info("Started educational session: " + sessionId);
}
```

---

## 🧪 Testing Strategy

### **Unit Testing**
```java
// Test structure for all new components
@ExtendWith(MockitoExtension.class)
class NewFeatureTest {
    
    @Mock
    private Store mockStore;
    
    @Mock
    private Config mockConfig;
    
    private NewFeature feature;
    
    @BeforeEach
    void setUp() {
        feature = new NewFeature(mockStore, mockConfig);
        
        // Set educational environment
        System.setProperty("JAVELIN_LAB_ACK", "1");
    }
    
    @Test
    void testFeatureWithValidInput() {
        // Given
        JsonNode input = createValidInput();
        when(mockStore.getData()).thenReturn("mock-data");
        
        // When
        String result = feature.execute(input);
        
        // Then
        assertNotNull(result);
        assertFalse(result.startsWith("ERROR:"));
        verify(mockStore).getData();
    }
    
    @Test
    void testEducationalSafeguard() {
        // Remove educational environment
        System.clearProperty("JAVELIN_LAB_ACK");
        
        // When
        String result = feature.execute(createValidInput());
        
        // Then
        assertTrue(result.contains("educational use only"));
    }
    
    private JsonNode createValidInput() {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.createObjectNode()
            .put("action", "test")
            .put("target", "educational-target");
    }
}
```

### **Integration Testing**
```java
// Test full request-response cycles
@TestMethodOrder(OrderAnnotation.class)
class ApiIntegrationTest {
    
    private static Javalin app;
    private static final int TEST_PORT = 7879;
    
    @BeforeAll
    static void setUp() {
        System.setProperty("JAVELIN_LAB_ACK", "1");
        
        // Start test server
        app = Javalin.create().start(TEST_PORT);
        
        // Configure test routes
        ApiRoutes routes = new ApiRoutes(testConfig, testStore);
        routes.register(app);
    }
    
    @Test
    @Order(1)
    void testAgentRegistration() {
        // Test complete agent registration flow
        Response response = given()
            .header("Authorization", "Bearer test-token")
            .contentType("application/json")
            .body("""
                {
                    "id": "test-agent",
                    "os": "Linux",
                    "java": "21", 
                    "user": "test"
                }
                """)
            .when()
            .post("http://localhost:" + TEST_PORT + "/api/bots/register")
            .then()
            .statusCode(200)
            .extract().response();
            
        assertEquals("registered", response.jsonPath().getString("status"));
    }
    
    @AfterAll
    static void tearDown() {
        if (app != null) {
            app.stop();
        }
    }
}
```

### **Security Testing**
```java
// Verify educational safeguards
class SecurityTest {
    
    @Test
    void testEducationalSafeguardRequired() {
        // Clear educational environment
        System.clearProperty("JAVELIN_LAB_ACK");
        
        // Attempt to start without safeguard
        assertThrows(SecurityException.class, () -> {
            new Main().start();
        });
    }
    
    @Test
    void testAuthenticationRequired() {
        Response response = given()
            // No Authorization header
            .contentType("application/json")
            .when()
            .get("http://localhost:7878/api/admin/bots")
            .then()
            .statusCode(401)
            .extract().response();
            
        assertTrue(response.body().asString().contains("Unauthorized"));
    }
    
    @Test
    void testInputValidation() {
        // Test SQL injection prevention
        String maliciousInput = "'; DROP TABLE bots; --";
        
        Response response = given()
            .header("Authorization", "Bearer test-token")
            .contentType("application/json")
            .body("""
                {
                    "id": "%s",
                    "os": "Linux",
                    "java": "21",
                    "user": "test"
                }
                """.formatted(maliciousInput))
            .when()
            .post("http://localhost:7878/api/bots/register")
            .then()
            .statusCode(400)  // Should reject malicious input
            .extract().response();
    }
}
```

---

## 📝 Code Style & Standards

### **Java Code Standards**
```java
// Follow Google Java Style with educational enhancements

/**
 * Educational class documentation must include:
 * - Educational purpose and objectives
 * - Attack techniques demonstrated  
 * - Detection opportunities for blue teams
 * - Ethical use considerations
 */
public class EducationalComponent {
    
    // Use descriptive names that explain educational purpose
    private final Logger educationalLogger = Logger.getLogger(EducationalComponent.class.getName());
    
    /**
     * Demonstrates [specific technique] for cybersecurity education.
     * 
     * @param params Task parameters following documented schema
     * @return Educational output formatted for learning objectives
     * @throws SecurityException if educational safeguards not met
     */
    public String demonstrateSecurityConcept(JsonNode params) throws SecurityException {
        // Educational safeguard - always first check
        validateEducationalEnvironment();
        
        // Log for educational tracking
        educationalLogger.info("Executing educational demonstration: " + getClass().getSimpleName());
        
        // Implementation with educational focus
        return executeEducationalTask(params);
    }
    
    private void validateEducationalEnvironment() throws SecurityException {
        if (System.getenv("JAVELIN_LAB_ACK") == null) {
            throw new SecurityException("Educational acknowledgment required");
        }
    }
}
```

### **Documentation Standards**
```markdown
# Every new feature must include:

## Educational Purpose
Clear explanation of what cybersecurity concept is being demonstrated.

## Learning Objectives
- What will red teams learn?
- What detection opportunities does this provide blue teams?
- What forensic artifacts should incident responders look for?

## Usage Examples
Complete, working examples that instructors can use in class.

## Security Considerations
- Potential for misuse
- Detection signatures
- Mitigation strategies
```

---

## 🔄 Contribution Workflow

### **Development Process**
1. **Issue Creation**: Create GitHub issue describing educational enhancement
2. **Design Discussion**: Discuss approach with maintainers
3. **Feature Branch**: Create branch from `main`
4. **Implementation**: Develop with tests and documentation
5. **Educational Review**: Verify educational value and ethical considerations
6. **Pull Request**: Submit PR with comprehensive description
7. **Code Review**: Address feedback from maintainers
8. **Merge**: Squash and merge to `main`

### **Git Conventions**
```bash
# Branch naming
feature/task-persistence-mechanisms
fix/agent-connection-stability
docs/detection-signatures-update

# Commit messages
feat: add browser credential harvesting task for education

- Implements Chrome/Firefox password extraction
- Demonstrates credential storage vulnerabilities
- Includes detection signatures for blue teams
- Educational value: shows real-world password theft techniques

BREAKING CHANGE: requires new database schema for credential tracking
```

### **Pull Request Template**
```markdown
## Educational Enhancement Description
Brief description of the cybersecurity education value this PR provides.

## Type of Change
- [ ] New educational task type
- [ ] Web interface improvement  
- [ ] Detection signature addition
- [ ] Documentation enhancement
- [ ] Bug fix with educational impact
- [ ] Performance improvement

## Educational Testing Checklist
- [ ] Educational safeguards verified (`JAVELIN_LAB_ACK` required)
- [ ] No potential for unauthorized use
- [ ] Clear learning objectives documented
- [ ] Detection opportunities identified
- [ ] Ethical use guidelines followed

## Technical Testing
- [ ] Unit tests pass (`./gradlew test`)
- [ ] Integration tests pass
- [ ] Code style checks pass (`./gradlew spotlessCheck`)
- [ ] Mobile interface responsive (if applicable)
- [ ] API documentation updated (if applicable)

## Learning Impact
Describe how this change enhances cybersecurity education:
- What will students learn?
- How does this help security professionals?
- What defensive value does this provide?

## Breaking Changes
List any breaking changes and migration steps.

## Additional Context
Screenshots, example outputs, or other relevant context.
```

---

## 🔍 Debugging & Troubleshooting

### **Common Development Issues**

#### **Educational Safeguards**
```bash
# Problem: Code runs in non-educational environment
# Solution: Always verify environment variable

export JAVELIN_LAB_ACK=1  # Required for all development
```

#### **Build Issues**
```bash
# Clean rebuild
./gradlew clean build

# Dependency conflicts
./gradlew dependencies --configuration runtimeClasspath

# OutOfMemory during build
export GRADLE_OPTS="-Xmx4g"
```

#### **Database Issues**
```bash
# Reset SQLite database
rm server/javelin-server.db

# Check database schema
sqlite3 server/javelin-server.db ".schema"

# View agent connections
sqlite3 server/javelin-server.db "SELECT * FROM bots;"
```

### **Debugging Agent Communication**
```bash
# Enable debug logging
export JAVA_OPTS="-Djava.util.logging.level=FINE"

# Monitor HTTP traffic
tcpdump -i lo -A 'port 7878'

# Test agent connectivity
curl -H "Authorization: Bearer demo-token" \
     -H "X-Bot-ID: test-agent" \
     http://localhost:7878/api/beacon
```

### **Frontend Debugging**
```javascript
// Enable debug mode in browser console
localStorage.setItem('javelin-debug', 'true');

// Monitor API calls
const originalFetch = window.fetch;
window.fetch = function(...args) {
    console.log('API Call:', args);
    return originalFetch(...args)
        .then(response => {
            console.log('API Response:', response);
            return response;
        });
};
```

---

## 🚀 Release Process

### **Version Management**
```bash
# Update version in all modules
./gradlew updateVersion -Pversion=1.1.0

# Create release branch
git checkout -b release/1.1.0

# Update documentation
# Update CHANGELOG.md
# Verify all tests pass
./gradlew clean build test

# Tag release
git tag -a v1.1.0 -m "Educational enhancements for v1.1.0"
git push origin v1.1.0
```

### **Release Checklist**
- [ ] All educational safeguards verified
- [ ] Documentation updated
- [ ] Security review completed
- [ ] Detection signatures updated
- [ ] Example exercises tested
- [ ] Mobile interface verified across devices
- [ ] Performance benchmarks meet requirements
- [ ] Educational value assessment completed

---

## 🤝 Getting Help

### **Development Support**
- **GitHub Discussions**: Technical questions and feature discussions
- **GitHub Issues**: Bug reports and enhancement requests
- **Documentation**: Comprehensive guides in `docs/` directory

### **Educational Support**
- **Instructor Resources**: Teaching guides and exercise materials
- **Training Materials**: Hands-on labs and demonstrations
- **Security Community**: Connections with cybersecurity educators

### **Code of Conduct**
All contributors must follow our educational mission:
- **Constructive Purpose**: Enhance cybersecurity education and defense
- **Ethical Use**: Support authorized research and training only
- **Collaborative Spirit**: Help others learn and grow in cybersecurity
- **Professional Conduct**: Maintain respectful, inclusive environment

---

*For deployment strategies, see [Deployment Guide](DEPLOYMENT.md). For detection and signatures, see [Detection Guide](DETECTION.md).*