# 🛡️ Detection & Signatures

> **Blue Team Guide to Detecting Javelin RAT Framework**  
> Comprehensive detection strategies and signatures for cybersecurity defense training

## 🎯 Detection Overview

This guide provides security professionals with comprehensive detection methods for the Javelin RAT framework. Understanding these signatures helps both **defensive training** and **red team evasion** education.

### **Detection Categories**
- **🌐 Network-Based Detection**: Traffic analysis and behavioral patterns
- **🖥️ Host-Based Detection**: Process, file, and system artifacts  
- **📊 Behavioral Analysis**: User and system behavioral anomalies
- **📈 Temporal Patterns**: Time-based attack progression indicators
- **🔍 Forensic Artifacts**: Post-incident investigation evidence

---

## 🌐 Network-Based Detection

### **HTTP Beaconing Patterns**

#### **Traffic Characteristics**
The Javelin agent uses predictable HTTP patterns that are easily detectable:

```bash
# Basic traffic pattern
GET /api/beacon HTTP/1.1
Host: c2.example.com:7878
User-Agent: Java/21.0.1
Authorization: Bearer demo-token
X-Bot-ID: jaopd-laptop-java21

# Response pattern
HTTP/1.1 200 OK
Content-Type: application/json
Content-Length: 245

{
  "status": "ok",
  "tasks": []
}
```

#### **Suricata Rules**
```yaml
# Javelin C2 Communication Detection
alert http any any -> any any (
    msg:"Javelin RAT C2 Beacon";
    flow:established,to_server;
    http.method; content:"GET";
    http.uri; content:"/api/beacon";
    http.user_agent; content:"Java/";
    http.header; content:"X-Bot-ID";
    threshold: type limit, track by_src, count 5, seconds 300;
    classtype:trojan-activity;
    sid:1000001;
    rev:1;
)

# Javelin Task Creation
alert http any any -> any any (
    msg:"Javelin RAT Task Creation";
    flow:established,to_server;
    http.method; content:"POST";
    http.uri; content:"/api/tasks";
    http.request_body; content:"botId";
    http.request_body; content:"type";
    classtype:trojan-activity;
    sid:1000002;
    rev:1;
)

# Javelin Result Submission
alert http any any -> any any (
    msg:"Javelin RAT Result Submission";
    flow:established,to_server;
    http.method; content:"POST";
    http.uri; content:"/api/results";
    http.request_body; content:"taskId";
    http.request_body; content:"output";
    classtype:trojan-activity;
    sid:1000003;
    rev:1;
)

# Javelin Agent Registration
alert http any any -> any any (
    msg:"Javelin RAT Agent Registration";
    flow:established,to_server;
    http.method; content:"POST";
    http.uri; content:"/api/bots/register";
    http.request_body; content:"java";
    http.request_body; content:"user";
    classtype:trojan-activity;
    sid:1000004;
    rev:1;
)
```

#### **YARA Network Rules**
```yaml
rule Javelin_HTTP_Communication
{
    meta:
        description = "Detects Javelin RAT HTTP communication patterns"
        author = "Blue Team Education"
        date = "2026-05-03"
        severity = "high"
        category = "network"
        
    strings:
        $beacon_uri = "/api/beacon"
        $task_uri = "/api/tasks"
        $result_uri = "/api/results"
        $register_uri = "/api/bots/register"
        $user_agent = "Java/"
        $auth_header = "Authorization: Bearer"
        $bot_header = "X-Bot-ID:"
        $json_content = "application/json"
        
    condition:
        any of ($beacon_uri, $task_uri, $result_uri, $register_uri) and
        $user_agent and
        ($auth_header or $bot_header) and
        $json_content
}
```

### **DNS Detection**
```bash
# Detect suspicious Java-related DNS queries
# (If agents use domain names instead of IPs)

# PowerShell DNS monitoring
Get-WinEvent -FilterHashtable @{LogName='Microsoft-Windows-DNS-Client/Operational'} |
Where-Object {$_.Message -like "*javelin*" -or $_.Message -like "*c2*"}

# Linux DNS monitoring with tcpdump
tcpdump -i any -n 'port 53' | grep -E "(javelin|c2|rat)"
```

### **TLS/SSL Certificate Analysis**
```bash
# Check for weak or suspicious certificates
openssl s_client -connect suspicious-domain.com:443 -showcerts

# Look for:
# - Self-signed certificates
# - Short validity periods
# - Suspicious subject names
# - Weak encryption algorithms
```

---

## 🖥️ Host-Based Detection

### **Process Detection**

#### **Process Characteristics**
Javelin agents exhibit specific process patterns:

```bash
# Typical Javelin agent process
/usr/bin/java -jar javelin-agent.jar

# With full command line arguments
java -Djava.awt.headless=true -jar /tmp/.hidden/agent.jar

# Running from suspicious locations
java -jar /tmp/agent.jar
java -jar ~/.cache/system-update.jar
java -jar /opt/maintenance/service.jar
```

#### **PowerShell Detection Scripts**
```powershell
# Detect Java processes with network connections
Get-NetTCPConnection | Where-Object {$_.State -eq "Established"} |
ForEach-Object {
    $process = Get-Process -Id $_.OwningProcess -ErrorAction SilentlyContinue
    if ($process -and $process.ProcessName -eq "java") {
        $cmdLine = (Get-CimInstance -Class Win32_Process -Filter "ProcessId = $($process.Id)").CommandLine
        if ($cmdLine -like "*jar*") {
            Write-Host "Suspicious Java process: $cmdLine"
            Write-Host "Remote endpoint: $($_.RemoteAddress):$($_.RemotePort)"
        }
    }
}

# Check for Java processes in suspicious locations
Get-WmiObject -Class Win32_Process | Where-Object {
    $_.CommandLine -like "*java*" -and
    ($_.CommandLine -like "*tmp*" -or 
     $_.CommandLine -like "*cache*" -or
     $_.CommandLine -like "*temp*")
} | Select-Object ProcessId, CommandLine, CreationDate
```

#### **Linux Detection Scripts**
```bash
#!/bin/bash
# detect_javelin.sh - Comprehensive Javelin detection

echo "=== Javelin RAT Detection Script ==="

# Check for Java processes with network connections
echo "[+] Checking Java processes with network connections..."
netstat -tulpn 2>/dev/null | grep java | while read line; do
    pid=$(echo $line | awk '{print $7}' | cut -d/ -f1)
    if [ "$pid" != "-" ]; then
        cmdline=$(cat /proc/$pid/cmdline 2>/dev/null | tr '\0' ' ')
        echo "Suspicious: PID $pid - $cmdline"
    fi
done

# Check for suspicious Java processes
echo "[+] Checking for suspicious Java processes..."
ps aux | grep java | grep -v grep | while read line; do
    echo "$line" | grep -E "(tmp|cache|hidden|\.jar)" && 
        echo "ALERT: Suspicious Java process detected"
done

# Check for fake sudo in PATH
echo "[+] Checking for sudo PATH hijacking..."
which -a sudo | while read sudo_path; do
    if [ "$sudo_path" != "/usr/bin/sudo" ] && [ "$sudo_path" != "/bin/sudo" ]; then
        echo "ALERT: Fake sudo detected at $sudo_path"
        file "$sudo_path"
        cat "$sudo_path" 2>/dev/null | head -10
    fi
done

# Check for sudo harvest files
echo "[+] Checking for credential harvest files..."
find /home -name ".sudo_harvest" 2>/dev/null | while read file; do
    echo "ALERT: Credential harvest file found: $file"
    wc -l "$file"
done

# Check for persistence mechanisms
echo "[+] Checking for persistence mechanisms..."

# Cron jobs
crontab -l 2>/dev/null | grep -E "(java|jar)" &&
    echo "ALERT: Suspicious cron job found"

# Systemd services
systemctl --user list-units --type=service 2>/dev/null | grep -E "(java|jar)" &&
    echo "ALERT: Suspicious systemd service found"

# Shell profile modifications
grep -r "java.*jar" ~/.bashrc ~/.profile ~/.zshrc 2>/dev/null &&
    echo "ALERT: Shell profile persistence found"
```

### **File System Artifacts**

#### **Suspicious File Locations**
```bash
# Common Javelin deployment locations
/tmp/javelin-agent.jar
/tmp/.hidden/agent.jar
~/.cache/system-update.jar
/opt/maintenance/service.jar
/var/tmp/.system/agent.jar

# Fake sudo binaries
/tmp/sudo
/usr/local/bin/sudo
~/.local/bin/sudo

# Credential harvest files
~/.sudo_harvest
/tmp/.passwords
~/.browser_data
```

#### **YARA File Detection Rules**
```yaml
rule Javelin_Agent_JAR
{
    meta:
        description = "Detects Javelin RAT agent JAR files"
        author = "Blue Team Education"
        date = "2026-05-03"
        severity = "high"
        
    strings:
        $class1 = "lab/javelin/agent/Main"
        $class2 = "lab/javelin/agent/ClientLoop"
        $class3 = "lab/javelin/agent/tasks/TaskDispatcher"
        $string1 = "JAVELIN_LAB_ACK"
        $string2 = "JAVELIN_SERVER_URL"
        $string3 = "Authorization: Bearer"
        $manifest = "META-INF/MANIFEST.MF"
        
    condition:
        uint16(0) == 0x4b50 and  // ZIP header
        $manifest and
        (any of ($class*) or 2 of ($string*))
}

rule Javelin_Fake_Sudo
{
    meta:
        description = "Detects Javelin fake sudo binary"
        author = "Blue Team Education" 
        date = "2026-05-03"
        severity = "critical"
        
    strings:
        $shebang = "#!/bin/bash"
        $prompt = "[sudo] password for"
        $harvest = ".sudo_harvest"
        $real_sudo = "/usr/bin/sudo"
        
    condition:
        $shebang at 0 and
        all of ($prompt, $harvest, $real_sudo)
}

rule Javelin_Persistence_Script
{
    meta:
        description = "Detects Javelin persistence installation"
        author = "Blue Team Education"
        date = "2026-05-03"
        severity = "high"
        
    strings:
        $cron = "crontab -l"
        $systemd = "systemctl --user"
        $java_jar = "java -jar"
        $nohup = "nohup"
        $background = ">/dev/null 2>&1 &"
        
    condition:
        ($cron or $systemd) and
        $java_jar and
        ($nohup or $background)
}
```

### **Registry Detection (Windows)**
```powershell
# Check for Java-based persistence in Registry
$regPaths = @(
    "HKCU:\Software\Microsoft\Windows\CurrentVersion\Run",
    "HKLM:\Software\Microsoft\Windows\CurrentVersion\Run",
    "HKCU:\Software\Microsoft\Windows\CurrentVersion\RunOnce",
    "HKLM:\Software\Microsoft\Windows\CurrentVersion\RunOnce"
)

foreach ($path in $regPaths) {
    Get-ItemProperty $path -ErrorAction SilentlyContinue | 
    ForEach-Object {
        $_.PSObject.Properties | Where-Object {
            $_.Value -like "*java*jar*"
        } | ForEach-Object {
            Write-Host "Suspicious registry entry: $($_.Name) = $($_.Value)"
        }
    }
}
```

---

## 📊 Behavioral Analysis

### **User Behavior Anomalies**

#### **Command Execution Patterns**
```bash
# Unusual command sequences that suggest RAT activity

# Rapid system enumeration
whoami && hostname && uname -a && ps aux | head -20

# Credential harvesting attempts
cat /etc/passwd && ls -la ~/.ssh && cat ~/.bash_history

# Network reconnaissance
netstat -tulpn && ss -tuln && ip route show

# Browser data access
ls -la ~/.mozilla/firefox/*/logins.json
ls -la ~/.config/google-chrome/*/Login\ Data
```

#### **Syslog Pattern Detection**
```bash
# Detect rapid command execution (potential RAT automation)
grep "COMMAND" /var/log/auth.log | awk '{print $1, $2, $3}' | 
uniq -c | awk '$1 > 10 {print "Suspicious activity at", $2, $3, $4, "- Commands:", $1}'

# Detect sudo usage spikes
grep "sudo.*COMMAND" /var/log/auth.log | 
awk '{print $1, $2}' | uniq -c | awk '$1 > 5 {print "High sudo usage:", $0}'

# Detect browser file access
grep -E "(firefox|chrome|Login Data|logins.json)" /var/log/syslog | 
grep -E "(cat|cp|sqlite)" && echo "ALERT: Browser credential access detected"
```

### **Network Behavior Analysis**

#### **Connection Pattern Detection**
```python
#!/usr/bin/env python3
# network_behavior_analysis.py

import re
import subprocess
from collections import defaultdict, Counter
from datetime import datetime, timedelta

def analyze_connections():
    """Analyze network connections for RAT-like patterns."""
    
    # Get network connections
    result = subprocess.run(['netstat', '-tuln'], capture_output=True, text=True)
    
    # Parse connections
    connections = []
    for line in result.stdout.split('\n'):
        if ':7878' in line:  # Default Javelin C2 port
            print(f"ALERT: Connection to Javelin default port detected: {line}")
            
    # Check for periodic connections (beacon pattern)
    check_periodic_connections()

def check_periodic_connections():
    """Check for periodic network activity indicating beaconing."""
    
    # Monitor for 5 minutes and detect patterns
    connections = defaultdict(list)
    
    for i in range(300):  # 5 minutes
        result = subprocess.run(['ss', '-tuln'], capture_output=True, text=True)
        timestamp = datetime.now()
        
        for line in result.stdout.split('\n'):
            if 'ESTAB' in line and '7878' in line:
                connections['suspicious'].append(timestamp)
        
        time.sleep(1)
    
    # Analyze for beacon patterns (5-7 second intervals)
    if len(connections['suspicious']) > 10:
        intervals = []
        for i in range(1, len(connections['suspicious'])):
            interval = (connections['suspicious'][i] - connections['suspicious'][i-1]).seconds
            intervals.append(interval)
        
        # Check for regular intervals (beacon pattern)
        common_intervals = Counter(intervals).most_common(3)
        for interval, count in common_intervals:
            if 4 <= interval <= 8 and count > 5:  # 5-7 second beacon +/- jitter
                print(f"ALERT: Beacon pattern detected - {interval}s intervals, {count} times")

if __name__ == "__main__":
    analyze_connections()
```

### **System Resource Monitoring**
```bash
# Monitor for unusual Java memory patterns
ps aux | awk '/java/ && !/grep/ {
    if ($6 > 100000) {  # > 100MB memory
        print "High memory Java process:", $2, $6"KB", $11
    }
}'

# Monitor for CPU spikes during screenshot/webcam capture
top -b -n 1 | awk '/java/ {
    if ($9 > 50) {  # > 50% CPU
        print "High CPU Java process:", $12, "CPU:", $9"%"
    }
}'
```

---

## 📈 Temporal Pattern Analysis

### **Time-Based Attack Progression**

#### **Attack Timeline Detection**
```python
#!/usr/bin/env python3
# timeline_analysis.py

import re
from datetime import datetime
from collections import defaultdict

class JavelinTimelineAnalyzer:
    def __init__(self):
        self.events = defaultdict(list)
    
    def parse_logs(self, log_file):
        """Parse system logs for Javelin-related events."""
        
        patterns = {
            'agent_start': r'java.*javelin.*agent',
            'beacon': r'GET.*api/beacon',
            'task_execution': r'POST.*api/tasks',
            'credential_harvest': r'sudo_harvest|\.sudo_harvest',
            'persistence': r'crontab|systemctl.*java',
            'screenshot': r'screenshot|Robot.*createScreenCapture',
            'file_access': r'cat.*passwd|ls.*\.ssh'
        }
        
        with open(log_file, 'r') as f:
            for line in f:
                timestamp_match = re.search(r'(\w{3}\s+\d{1,2}\s+\d{2}:\d{2}:\d{2})', line)
                if not timestamp_match:
                    continue
                
                timestamp = timestamp_match.group(1)
                
                for event_type, pattern in patterns.items():
                    if re.search(pattern, line, re.IGNORECASE):
                        self.events[event_type].append(timestamp)
    
    def analyze_attack_progression(self):
        """Analyze the typical attack kill chain progression."""
        
        stages = [
            ('initial_access', ['agent_start']),
            ('discovery', ['beacon', 'task_execution']),
            ('credential_access', ['credential_harvest', 'file_access']),
            ('persistence', ['persistence']),
            ('collection', ['screenshot'])
        ]
        
        print("=== Javelin Attack Timeline Analysis ===")
        
        for stage_name, event_types in stages:
            stage_events = []
            for event_type in event_types:
                stage_events.extend(self.events.get(event_type, []))
            
            if stage_events:
                print(f"{stage_name.upper()}: {len(stage_events)} events")
                print(f"  First seen: {min(stage_events) if stage_events else 'None'}")
                print(f"  Last seen: {max(stage_events) if stage_events else 'None'}")
            else:
                print(f"{stage_name.upper()}: No events detected")
        
        # Check for rapid progression (indicates automated attack)
        if self.check_rapid_progression():
            print("\nALERT: Rapid attack progression detected - likely automated RAT")
    
    def check_rapid_progression(self):
        """Check if attack stages progress rapidly (< 10 minutes)."""
        all_events = []
        for events in self.events.values():
            all_events.extend(events)
        
        if len(all_events) > 5:
            # Convert to datetime objects for comparison
            # This is simplified - real implementation would handle full timestamp parsing
            return True  # Placeholder for rapid progression logic
        
        return False

# Usage
analyzer = JavelinTimelineAnalyzer()
analyzer.parse_logs('/var/log/syslog')
analyzer.analyze_attack_progression()
```

### **Frequency Analysis**
```bash
# Analyze beacon frequency patterns
grep "api/beacon" /var/log/nginx/access.log | 
awk '{print $4}' | cut -d: -f2-3 | sort | uniq -c | 
awk '$1 > 10 {print "High beacon frequency:", $1, "requests at", $2}'

# Detect task bursts
grep "api/tasks" /var/log/nginx/access.log |
awk '{print substr($4,2,17)}' | sort | uniq -c |
awk '$1 > 5 {print "Task burst detected:", $1, "tasks at", $2}'
```

---

## 🔍 Forensic Artifacts

### **Memory Analysis**

#### **Volatility Commands for Javelin**
```bash
# Extract Java processes from memory dump
volatility -f memory.dump --profile=LinuxUbuntu2204x64 linux_pslist | grep java

# Extract Java process memory
volatility -f memory.dump --profile=LinuxUbuntu2204x64 linux_proc_maps -p [java_pid]

# Search for Javelin strings in memory
volatility -f memory.dump --profile=LinuxUbuntu2204x64 linux_yarascan -Y "JAVELIN_"

# Extract network connections
volatility -f memory.dump --profile=LinuxUbuntu2204x64 linux_netstat
```

#### **Java Heap Analysis**
```bash
# Capture heap dump of running agent
jcmd [java_pid] GC.run_finalization
jcmd [java_pid] VM.classloader_stats
jmap -dump:format=b,file=javelin_heap.hprof [java_pid]

# Analyze heap dump with Eclipse MAT or jhat
jhat -J-Xmx4g javelin_heap.hprof

# Look for:
# - lab.javelin.agent classes
# - HTTP client objects
# - Credential storage objects
# - Task execution state
```

### **Disk Forensics**

#### **File Recovery and Analysis**
```bash
# Recover deleted JAR files
foremost -t jar -i /dev/sda1 -o recovered_files/

# Search for Javelin-related files
find / -name "*javelin*" -o -name "*agent*" -o -name "*c2*" 2>/dev/null

# Check file metadata
stat /tmp/suspicious.jar
file /tmp/suspicious.jar
strings /tmp/suspicious.jar | grep -E "(javelin|agent|c2)"

# Extract JAR contents for analysis
mkdir jar_analysis
cd jar_analysis
unzip /tmp/suspicious.jar
find . -name "*.class" | head -10
```

#### **Database Forensics**
```bash
# Analyze C2 server SQLite database
sqlite3 javelin-server.db ".tables"
sqlite3 javelin-server.db "SELECT * FROM bots;"
sqlite3 javelin-server.db "SELECT * FROM tasks ORDER BY created_at DESC LIMIT 20;"

# Extract communication history
sqlite3 javelin-server.db "
SELECT 
    b.id as agent_id,
    b.os,
    b.user_name,
    t.type as task_type,
    t.status,
    t.created_at,
    length(t.output) as output_size
FROM bots b 
LEFT JOIN tasks t ON b.id = t.bot_id 
ORDER BY t.created_at DESC;
"
```

### **Log Analysis**

#### **Web Server Log Patterns**
```bash
# Nginx/Apache log analysis for Javelin C2
grep "api/beacon" /var/log/nginx/access.log | 
awk '{print $1, $7, $9}' | sort | uniq -c | sort -nr

# Extract User-Agent patterns
grep "Java/" /var/log/nginx/access.log | 
awk -F'"' '{print $(NF-1)}' | sort | uniq -c

# Find task creation patterns
grep "POST.*api/tasks" /var/log/nginx/access.log |
awk '{print $1, $4, $7}' | sort

# Analyze response codes
grep -E "(api/beacon|api/tasks|api/results)" /var/log/nginx/access.log |
awk '{print $7, $9}' | sort | uniq -c
```

#### **System Event Analysis**
```bash
# Process creation events
grep "execve" /var/log/audit/audit.log | grep java

# File access events  
grep -E "(openat|open)" /var/log/audit/audit.log | grep -E "(passwd|shadow|ssh)"

# Network events
grep "connect" /var/log/audit/audit.log | grep "7878"
```

---

## 📋 Detection Playbook

### **Incident Response Workflow**

#### **Initial Detection**
```bash
#!/bin/bash
# javelin_incident_response.sh

echo "=== Javelin RAT Incident Response ==="

# Step 1: Immediate containment
echo "[1] Checking for active Javelin processes..."
JAVA_PROCS=$(ps aux | grep java | grep -v grep)
if [ ! -z "$JAVA_PROCS" ]; then
    echo "Java processes found:"
    echo "$JAVA_PROCS"
    echo "Consider killing suspicious processes"
fi

# Step 2: Network isolation
echo "[2] Checking network connections..."
SUSPICIOUS_CONNS=$(netstat -tulpn | grep -E "(7878|8080|9999)")
if [ ! -z "$SUSPICIOUS_CONNS" ]; then
    echo "Suspicious network connections:"
    echo "$SUSPICIOUS_CONNS"
    echo "Consider blocking these connections at firewall"
fi

# Step 3: Evidence preservation
echo "[3] Preserving evidence..."
mkdir -p /tmp/javelin_incident_$(date +%Y%m%d_%H%M%S)
cd /tmp/javelin_incident_$(date +%Y%m%d_%H%M%S)

# Capture running processes
ps aux > processes.txt

# Capture network connections  
netstat -tulpn > network_connections.txt
ss -tuln > socket_statistics.txt

# Capture system info
uname -a > system_info.txt
date > timestamp.txt

# Look for artifacts
find /tmp -name "*sudo*" -o -name "*.jar" > suspicious_files.txt 2>/dev/null
crontab -l > crontab_backup.txt 2>/dev/null

echo "Evidence collected in $(pwd)"
```

### **Eradication Checklist**

#### **Complete Javelin Removal**
```bash
#!/bin/bash
# eradicate_javelin.sh

echo "=== Javelin RAT Eradication ==="

# Kill suspicious Java processes
echo "[1] Terminating Java processes..."
pkill -f "java.*jar"

# Remove fake sudo
echo "[2] Removing fake sudo binaries..."
find /tmp -name "sudo" -type f -delete 2>/dev/null
find ~/.local/bin -name "sudo" -type f -delete 2>/dev/null

# Clean up credential harvest files
echo "[3] Removing credential harvest files..."
rm -f ~/.sudo_harvest
rm -f /tmp/.passwords
rm -f ~/.browser_data

# Remove persistence mechanisms
echo "[4] Removing persistence..."

# Remove cron jobs
crontab -l | grep -v java | crontab -

# Remove systemd services
systemctl --user list-units --type=service | grep -E "(java|jar)" | 
awk '{print $1}' | while read service; do
    systemctl --user disable "$service"
    systemctl --user stop "$service"
done

# Clean shell profiles
sed -i '/java.*jar/d' ~/.bashrc ~/.profile ~/.zshrc 2>/dev/null

# Remove suspicious JAR files
find /tmp -name "*.jar" -delete 2>/dev/null
find ~/.cache -name "*.jar" -delete 2>/dev/null

echo "Eradication complete"
```

---

## 🎓 Educational Detection Exercises

### **Blue Team Training Scenarios**

#### **Exercise 1: Network Detection**
```bash
# Scenario: Detect active Javelin C2 communication
# Students should use network monitoring tools to identify:

1. HTTP beacon patterns every 5-7 seconds
2. Java User-Agent strings in HTTP requests
3. POST requests to /api/tasks and /api/results
4. Authorization header with Bearer tokens

# Tools to use:
- Wireshark packet analysis
- tcpdump command-line capture
- Suricata rule creation
- Zeek/Bro log analysis
```

#### **Exercise 2: Host-Based Detection**
```bash
# Scenario: Identify Javelin agent on compromised system
# Students should look for:

1. Java processes with network connections
2. Suspicious JAR files in temp directories
3. Fake sudo binaries in PATH
4. Credential harvest files

# Tools to use:
- ps aux and netstat analysis
- find commands for file discovery
- YARA rule creation and scanning
- Process monitoring with osquery
```

#### **Exercise 3: Behavioral Analysis**
```bash
# Scenario: Analyze logs for attack progression
# Students should identify:

1. Rapid system enumeration commands
2. Privilege escalation attempts
3. Credential access patterns
4. Persistence installation

# Tools to use:
- Log analysis with grep/awk/sed
- SIEM correlation rules
- Timeline analysis tools
- Statistical analysis of command patterns
```

### **Red Team Evasion Training**

#### **Evasion Techniques to Teach**
```bash
# Show students how attackers might evade detection:

1. User-Agent randomization
2. Beacon timing randomization (jitter)
3. HTTP traffic encryption
4. Process name spoofing
5. Alternative persistence mechanisms
6. Log evasion techniques

# Educational value: Understanding evasion helps blue teams prepare
```

---

## 🔧 Detection Tool Configuration

### **SIEM Integration**

#### **Splunk Searches**
```bash
# Javelin beacon detection
index=network sourcetype=access_combined 
| search "/api/beacon" OR "/api/tasks" OR "/api/results"
| stats count by src_ip, uri_path
| where count > 10

# Java process with network activity
index=endpoint sourcetype=process_events
| search process_name="java" AND network_connections=*
| eval suspicious=if(like(command_line,"%jar%"),1,0)
| where suspicious=1

# Rapid command execution
index=endpoint sourcetype=shell_commands
| bin _time span=1m
| stats count by _time, user, host
| where count > 20
```

#### **ElasticSearch Queries**
```json
{
  "query": {
    "bool": {
      "must": [
        {
          "term": {
            "process.name": "java"
          }
        },
        {
          "exists": {
            "field": "network.connections"
          }
        },
        {
          "wildcard": {
            "process.command_line": "*jar*"
          }
        }
      ]
    }
  }
}
```

### **Automated Detection Scripts**

#### **Continuous Monitoring**
```python
#!/usr/bin/env python3
# javelin_monitor.py

import time
import subprocess
import json
from datetime import datetime

class JavelinMonitor:
    def __init__(self):
        self.alerts = []
    
    def monitor_processes(self):
        """Monitor for suspicious Java processes."""
        result = subprocess.run(['ps', 'aux'], capture_output=True, text=True)
        
        for line in result.stdout.split('\n'):
            if 'java' in line and 'jar' in line:
                # Check for suspicious characteristics
                if any(x in line for x in ['/tmp/', '.cache/', 'hidden']):
                    self.create_alert('suspicious_process', line)
    
    def monitor_network(self):
        """Monitor for Javelin C2 communication."""
        result = subprocess.run(['netstat', '-tuln'], capture_output=True, text=True)
        
        for line in result.stdout.split('\n'):
            if ':7878' in line or ':8080' in line:
                self.create_alert('suspicious_network', line)
    
    def monitor_files(self):
        """Monitor for Javelin artifacts."""
        suspicious_files = [
            '/tmp/sudo',
            '~/.sudo_harvest',
            '/tmp/*.jar'
        ]
        
        for file_pattern in suspicious_files:
            result = subprocess.run(['find', '/tmp', '/home', '-name', file_pattern], 
                                  capture_output=True, text=True)
            if result.stdout:
                self.create_alert('suspicious_file', result.stdout)
    
    def create_alert(self, alert_type, details):
        """Create security alert."""
        alert = {
            'timestamp': datetime.now().isoformat(),
            'type': alert_type,
            'severity': 'high',
            'details': details.strip(),
            'source': 'javelin_monitor'
        }
        
        self.alerts.append(alert)
        print(f"ALERT: {alert_type} - {details.strip()}")
    
    def run(self):
        """Main monitoring loop."""
        print("Starting Javelin RAT monitoring...")
        
        while True:
            try:
                self.monitor_processes()
                self.monitor_network()
                self.monitor_files()
                
                time.sleep(30)  # Check every 30 seconds
                
            except KeyboardInterrupt:
                print("\nMonitoring stopped")
                break

if __name__ == "__main__":
    monitor = JavelinMonitor()
    monitor.run()
```

---

*This detection guide complements the [Architecture Guide](ARCHITECTURE.md) and [API Reference](API.md) to provide comprehensive security coverage for educational environments.*