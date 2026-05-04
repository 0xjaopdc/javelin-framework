# 🚀 Deployment Guide

> **Production Deployment Options for Javelin Educational Framework**  
> Comprehensive deployment strategies for cybersecurity labs and training environments

## 🎯 Deployment Overview

The Javelin framework is designed for **educational cybersecurity environments** with multiple deployment options depending on lab scale, security requirements, and educational objectives.

### **Deployment Scenarios**
- **🏠 Local Lab**: Single-machine development and testing
- **🎓 Classroom Environment**: Multi-student lab with controlled network
- **☁️ Cloud Training**: Scalable cloud-based cybersecurity labs
- **🔒 Enterprise Training**: Corporate security training environments
- **🏟️ CTF/Competition**: Large-scale competitive cybersecurity events

---

## 🏠 Local Development Deployment

### **Quick Start (Single Machine)**
Perfect for individual learning and framework development.

#### **Prerequisites**
```bash
# System requirements
- Java 21+ (OpenJDK recommended)
- 4GB+ RAM
- 10GB+ storage
- Network connectivity for agent testing
```

#### **Build & Deploy**
```bash
# Clone and build
git clone https://github.com/your-org/javelin.git
cd javelin

# Build all components
./gradlew clean build shadowJar

# Start C2 server
export JAVELIN_LAB_ACK=1
export JAVELIN_AUTH_TOKEN=your-secure-token
java -jar server/build/libs/javelin-server.jar

# Deploy agent (different terminal/VM)
export JAVELIN_LAB_ACK=1  
export JAVELIN_SERVER_URL=http://localhost:7878
export JAVELIN_AUTH_TOKEN=your-secure-token
java -jar agent/build/libs/javelin-agent.jar
```

#### **Testing Setup**
```bash
# Access mobile interface
open http://localhost:7878

# Verify agent connection
curl -H "Authorization: Bearer your-secure-token" \
     http://localhost:7878/api/admin/bots
```

### **Docker Development Environment**
Containerized deployment for consistent environments.

#### **Docker Compose**
```yaml
# docker-compose.yml
version: '3.8'

services:
  javelin-c2:
    build: 
      context: .
      dockerfile: Dockerfile.server
    ports:
      - "7878:7878"
    environment:
      - JAVELIN_LAB_ACK=1
      - JAVELIN_AUTH_TOKEN=demo-token
      - JAVELIN_PORT=7878
    volumes:
      - ./data:/app/data
    networks:
      - javelin-net

  javelin-agent:
    build:
      context: .  
      dockerfile: Dockerfile.agent
    environment:
      - JAVELIN_LAB_ACK=1
      - JAVELIN_SERVER_URL=http://javelin-c2:7878
      - JAVELIN_AUTH_TOKEN=demo-token
    depends_on:
      - javelin-c2
    networks:
      - javelin-net

networks:
  javelin-net:
    driver: bridge
```

#### **Dockerfile.server**
```dockerfile
FROM openjdk:21-jre-slim

WORKDIR /app
COPY server/build/libs/javelin-server.jar app.jar
COPY server/src/main/resources/web/ web/

EXPOSE 7878

CMD ["java", "-jar", "app.jar"]
```

---

## 🎓 Classroom Environment

### **Network Architecture**
Isolated network environment for student cybersecurity training.

```
┌─────────────────────────────────────────────────────────────┐
│                    Classroom Network                        │
│                   (192.168.100.0/24)                       │
│                                                             │
│  ┌─────────────────┐    ┌─────────────────┐                │
│  │   Instructor    │    │   Student VMs   │                │
│  │   C2 Server     │    │   (Agents)      │                │
│  │ 192.168.100.10  │    │ 192.168.100.x   │                │
│  └─────────────────┘    └─────────────────┘                │
│           │                       │                        │
│           └───────┬───────────────┘                        │
│                   │                                        │
│              ┌─────────────────┐                           │
│              │  Network Switch │                           │
│              │   (Isolated)    │                           │
│              └─────────────────┘                           │
└─────────────────────────────────────────────────────────────┘
```

### **Instructor C2 Setup**
```bash
# Server configuration for classroom
export JAVELIN_LAB_ACK=1
export JAVELIN_PORT=7878
export JAVELIN_AUTH_TOKEN=$(openssl rand -hex 32)
export JAVELIN_BIND_ADDRESS=0.0.0.0  # Accept connections from any IP

# Database configuration
export JAVELIN_DB_PATH=/opt/javelin/classroom.db

# Start server with logging
java -Xmx2g \
     -Dlog.level=INFO \
     -jar javelin-server.jar 2>&1 | tee javelin.log
```

### **Student VM Preparation**
```bash
#!/bin/bash
# student-setup.sh - Deploy to each student VM

INSTRUCTOR_IP="192.168.100.10"
AUTH_TOKEN="shared-classroom-token"

# Configure student environment
export JAVELIN_LAB_ACK=1
export JAVELIN_SERVER_URL=http://${INSTRUCTOR_IP}:7878
export JAVELIN_AUTH_TOKEN=${AUTH_TOKEN}

# Install agent as service (educational persistence exercise)
sudo tee /etc/systemd/system/javelin-agent.service > /dev/null <<EOF
[Unit]
Description=Javelin Educational Agent
After=network.target

[Service]
Type=simple
User=student
ExecStart=/usr/bin/java -jar /opt/javelin/javelin-agent.jar
Environment=JAVELIN_LAB_ACK=1
Environment=JAVELIN_SERVER_URL=http://${INSTRUCTOR_IP}:7878
Environment=JAVELIN_AUTH_TOKEN=${AUTH_TOKEN}
Restart=always

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl enable javelin-agent
sudo systemctl start javelin-agent
```

### **Multi-Class Management**
```bash
# Class separation via authentication tokens
export CLASS_A_TOKEN=$(openssl rand -hex 16)
export CLASS_B_TOKEN=$(openssl rand -hex 16)

# Start multiple C2 instances
java -DJAVELIN_PORT=7878 -DJAVELIN_AUTH_TOKEN=$CLASS_A_TOKEN -jar javelin-server.jar &
java -DJAVELIN_PORT=7879 -DJAVELIN_AUTH_TOKEN=$CLASS_B_TOKEN -jar javelin-server.jar &
```

---

## ☁️ Cloud Training Deployment

### **AWS Deployment Architecture**
```
┌─────────────────────────────────────────────────────────────┐
│                       AWS VPC                              │
│                   (10.0.0.0/16)                            │
│                                                             │
│  ┌─────────────────┐    ┌─────────────────┐                │
│  │   Public Subnet │    │  Private Subnet │                │
│  │   (DMZ)         │    │  (Training VMs) │                │
│  │                 │    │                 │                │
│  │  ┌─────────────┐│    │ ┌─────────────┐ │                │
│  │  │ Application │││    │ │   Student   │ │                │
│  │  │ Load Balancer│││    │ │   EC2 VMs   │ │                │
│  │  └─────────────┘││    │ └─────────────┘ │                │
│  │        │        │    │                 │                │
│  │  ┌─────────────┐│    │ ┌─────────────┐ │                │
│  │  │ C2 Servers  │││    │ │  RDS MySQL  │ │                │
│  │  │ (ECS/EC2)   │││    │ │  (Optional) │ │                │
│  │  └─────────────┘││    │ └─────────────┘ │                │
│  └─────────────────┘    └─────────────────┘                │
└─────────────────────────────────────────────────────────────┘
```

### **Terraform Infrastructure**
```hcl
# main.tf - AWS infrastructure for Javelin training
provider "aws" {
  region = var.aws_region
}

# VPC for isolated training environment
resource "aws_vpc" "javelin_training" {
  cidr_block           = "10.0.0.0/16"
  enable_dns_hostnames = true
  enable_dns_support   = true

  tags = {
    Name        = "javelin-training-vpc"
    Environment = "education"
  }
}

# Public subnet for C2 servers
resource "aws_subnet" "public" {
  vpc_id            = aws_vpc.javelin_training.id
  cidr_block        = "10.0.1.0/24"
  availability_zone = "${var.aws_region}a"
  
  map_public_ip_on_launch = true

  tags = {
    Name = "javelin-public-subnet"
  }
}

# Private subnet for student VMs
resource "aws_subnet" "private" {
  vpc_id            = aws_vpc.javelin_training.id
  cidr_block        = "10.0.2.0/24" 
  availability_zone = "${var.aws_region}a"

  tags = {
    Name = "javelin-private-subnet"
  }
}

# Security group for C2 server
resource "aws_security_group" "c2_server" {
  name        = "javelin-c2-sg"
  description = "Security group for Javelin C2 server"
  vpc_id      = aws_vpc.javelin_training.id

  ingress {
    from_port   = 7878
    to_port     = 7878
    protocol    = "tcp"
    cidr_blocks = ["10.0.0.0/16"]  # Only internal access
  }

  ingress {
    from_port   = 443
    to_port     = 443
    protocol    = "tcp" 
    cidr_blocks = ["0.0.0.0/0"]    # HTTPS for instructors
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

# ECS cluster for C2 servers
resource "aws_ecs_cluster" "javelin" {
  name = "javelin-c2-cluster"
  
  capacity_providers = ["FARGATE"]
  
  default_capacity_provider_strategy {
    capacity_provider = "FARGATE"
    weight            = 1
  }
}

# ECS task definition
resource "aws_ecs_task_definition" "c2_server" {
  family                   = "javelin-c2"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = 1024
  memory                   = 2048
  execution_role_arn       = aws_iam_role.ecs_execution.arn

  container_definitions = jsonencode([
    {
      name  = "javelin-c2"
      image = "your-registry/javelin-server:latest"
      
      environment = [
        {
          name  = "JAVELIN_LAB_ACK"
          value = "1"
        },
        {
          name  = "JAVELIN_PORT"
          value = "7878"
        }
      ]
      
      secrets = [
        {
          name      = "JAVELIN_AUTH_TOKEN"
          valueFrom = aws_secretsmanager_secret.auth_token.arn
        }
      ]
      
      portMappings = [
        {
          containerPort = 7878
          protocol     = "tcp"
        }
      ]
      
      logConfiguration = {
        logDriver = "awslogs"
        options = {
          awslogs-group         = "/ecs/javelin-c2"
          awslogs-region        = var.aws_region
          awslogs-stream-prefix = "ecs"
        }
      }
    }
  ])
}
```

### **Kubernetes Deployment**
```yaml
# k8s-deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: javelin-c2-server
  labels:
    app: javelin-c2
spec:
  replicas: 3
  selector:
    matchLabels:
      app: javelin-c2
  template:
    metadata:
      labels:
        app: javelin-c2
    spec:
      containers:
      - name: javelin-server
        image: javelin/server:latest
        ports:
        - containerPort: 7878
        env:
        - name: JAVELIN_LAB_ACK
          value: "1"
        - name: JAVELIN_PORT
          value: "7878"
        - name: JAVELIN_AUTH_TOKEN
          valueFrom:
            secretKeyRef:
              name: javelin-auth
              key: token
        resources:
          requests:
            memory: "1Gi"
            cpu: "500m"
          limits:
            memory: "2Gi"  
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /health
            port: 7878
          initialDelaySeconds: 30
          periodSeconds: 10

---
apiVersion: v1
kind: Service
metadata:
  name: javelin-c2-service
spec:
  selector:
    app: javelin-c2
  ports:
    - protocol: TCP
      port: 7878
      targetPort: 7878
  type: LoadBalancer

---
apiVersion: v1
kind: Secret
metadata:
  name: javelin-auth
type: Opaque
data:
  token: <base64-encoded-token>
```

---

## 🔒 Enterprise Training Environment

### **Production-Grade Security**
Enhanced security configuration for corporate training.

#### **HTTPS/TLS Configuration**
```bash
# Generate SSL certificates
openssl req -x509 -newkey rsa:4096 -keyout javelin.key \
            -out javelin.crt -days 365 -nodes \
            -subj "/C=US/ST=State/L=City/O=Organization/CN=javelin.training.company.com"

# Nginx reverse proxy configuration
upstream javelin_backend {
    server 127.0.0.1:7878;
}

server {
    listen 443 ssl http2;
    server_name javelin.training.company.com;
    
    ssl_certificate /etc/ssl/certs/javelin.crt;
    ssl_certificate_key /etc/ssl/private/javelin.key;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers ECDHE-RSA-AES256-GCM-SHA512:DHE-RSA-AES256-GCM-SHA512;
    
    # Security headers
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
    add_header X-Frame-Options DENY;
    add_header X-Content-Type-Options nosniff;
    
    location / {
        proxy_pass http://javelin_backend;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # IP whitelist for corporate network
        allow 10.0.0.0/8;
        allow 192.168.0.0/16;
        deny all;
    }
}
```

#### **Advanced Authentication**
```bash
# LDAP/Active Directory integration
export JAVELIN_AUTH_TYPE=ldap
export JAVELIN_LDAP_URL=ldaps://ad.company.com:636
export JAVELIN_LDAP_BASE_DN="ou=Training,dc=company,dc=com"
export JAVELIN_LDAP_BIND_DN="cn=javelin-svc,ou=Services,dc=company,dc=com"
export JAVELIN_LDAP_BIND_PASSWORD="service-account-password"

# Multi-factor authentication
export JAVELIN_MFA_ENABLED=true
export JAVELIN_MFA_PROVIDER=totp
export JAVELIN_SESSION_TIMEOUT=3600  # 1 hour sessions
```

### **Audit & Compliance**
```bash
# Comprehensive logging configuration
export JAVELIN_LOG_LEVEL=INFO
export JAVELIN_AUDIT_LOG=/var/log/javelin/audit.log
export JAVELIN_ACCESS_LOG=/var/log/javelin/access.log
export JAVELIN_ERROR_LOG=/var/log/javelin/error.log

# Log rotation
cat > /etc/logrotate.d/javelin << EOF
/var/log/javelin/*.log {
    daily
    rotate 30
    compress
    delaycompress
    missingok
    create 644 javelin javelin
    postrotate
        systemctl reload javelin-server
    endscript
}
EOF
```

---

## 🏟️ CTF/Competition Deployment

### **High-Scale Architecture**
Designed for large cybersecurity competitions and events.

#### **Load-Balanced Configuration**
```yaml
# docker-compose-production.yml
version: '3.8'

services:
  nginx:
    image: nginx:alpine
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf
      - ./ssl:/etc/ssl/certs
    depends_on:
      - c2-1
      - c2-2
      - c2-3

  c2-1:
    image: javelin/server:latest
    environment:
      - JAVELIN_LAB_ACK=1
      - JAVELIN_PORT=7878
      - JAVELIN_AUTH_TOKEN_FILE=/run/secrets/auth_token
      - JAVELIN_DB_HOST=postgres
      - JAVELIN_REDIS_HOST=redis
    secrets:
      - auth_token
    depends_on:
      - postgres
      - redis

  c2-2:
    image: javelin/server:latest
    environment:
      - JAVELIN_LAB_ACK=1
      - JAVELIN_PORT=7878
      - JAVELIN_AUTH_TOKEN_FILE=/run/secrets/auth_token
      - JAVELIN_DB_HOST=postgres
      - JAVELIN_REDIS_HOST=redis
    secrets:
      - auth_token
    depends_on:
      - postgres
      - redis

  c2-3:
    image: javelin/server:latest
    environment:
      - JAVELIN_LAB_ACK=1
      - JAVELIN_PORT=7878
      - JAVELIN_AUTH_TOKEN_FILE=/run/secrets/auth_token
      - JAVELIN_DB_HOST=postgres
      - JAVELIN_REDIS_HOST=redis
    secrets:
      - auth_token
    depends_on:
      - postgres
      - redis

  postgres:
    image: postgres:15
    environment:
      - POSTGRES_DB=javelin
      - POSTGRES_USER=javelin
      - POSTGRES_PASSWORD_FILE=/run/secrets/db_password
    volumes:
      - postgres_data:/var/lib/postgresql/data
    secrets:
      - db_password

  redis:
    image: redis:7-alpine
    command: redis-server --requirepass /run/secrets/redis_password
    secrets:
      - redis_password

secrets:
  auth_token:
    external: true
  db_password:
    external: true
  redis_password:
    external: true

volumes:
  postgres_data:
```

#### **Auto-Scaling Configuration**
```yaml
# kubernetes-autoscale.yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: javelin-c2-hpa
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: javelin-c2-server
  minReplicas: 3
  maxReplicas: 20
  metrics:
  - type: Resource
    resource:
      name: cpu
      target:
        type: Utilization
        averageUtilization: 70
  - type: Resource
    resource:
      name: memory
      target:
        type: Utilization
        averageUtilization: 80
```

---

## 📊 Monitoring & Observability

### **Prometheus Monitoring**
```yaml
# prometheus.yml
global:
  scrape_interval: 15s

scrape_configs:
  - job_name: 'javelin-c2'
    static_configs:
      - targets: ['localhost:7878']
    metrics_path: '/metrics'
    bearer_token: 'monitoring-token'

  - job_name: 'javelin-agents'
    static_configs:
      - targets: ['10.0.1.100:8080', '10.0.1.101:8080']  # Agent metrics endpoints
```

### **Grafana Dashboard**
```json
{
  "dashboard": {
    "title": "Javelin C2 Monitoring",
    "panels": [
      {
        "title": "Connected Agents",
        "type": "singlestat",
        "targets": [
          {
            "expr": "javelin_connected_agents"
          }
        ]
      },
      {
        "title": "Tasks per Second",
        "type": "graph",
        "targets": [
          {
            "expr": "rate(javelin_tasks_total[5m])"
          }
        ]
      },
      {
        "title": "Agent Response Times",
        "type": "heatmap",
        "targets": [
          {
            "expr": "javelin_beacon_duration_seconds"
          }
        ]
      }
    ]
  }
}
```

### **Health Check Endpoints**
```bash
# Application health monitoring
curl -H "Authorization: Bearer monitoring-token" \
     http://localhost:7878/health

# Expected response:
{
  "status": "healthy",
  "uptime": "2h 15m 30s",
  "agents": {
    "total": 45,
    "online": 42,
    "recent": 2,
    "offline": 1
  },
  "tasks": {
    "pending": 5,
    "completed_last_hour": 234
  },
  "system": {
    "cpu_usage": 12.5,
    "memory_usage": 68.2,
    "disk_free": "45.2 GB"
  }
}
```

---

## 🔧 Configuration Management

### **Environment-Specific Configs**

#### **Development**
```bash
# dev.env
JAVELIN_LAB_ACK=1
JAVELIN_PORT=7878
JAVELIN_AUTH_TOKEN=demo-token
JAVELIN_LOG_LEVEL=DEBUG
JAVELIN_DB_PATH=./dev.db
JAVELIN_BIND_ADDRESS=127.0.0.1
```

#### **Staging**
```bash
# staging.env
JAVELIN_LAB_ACK=1
JAVELIN_PORT=7878
JAVELIN_AUTH_TOKEN_FILE=/secrets/auth-token
JAVELIN_LOG_LEVEL=INFO
JAVELIN_DB_HOST=staging-db.internal
JAVELIN_BIND_ADDRESS=0.0.0.0
JAVELIN_TLS_ENABLED=true
JAVELIN_TLS_CERT=/certs/staging.crt
JAVELIN_TLS_KEY=/certs/staging.key
```

#### **Production**
```bash
# production.env
JAVELIN_LAB_ACK=1
JAVELIN_PORT=7878
JAVELIN_AUTH_TOKEN_FILE=/secrets/auth-token
JAVELIN_LOG_LEVEL=WARN
JAVELIN_DB_HOST=prod-db.internal
JAVELIN_BIND_ADDRESS=0.0.0.0
JAVELIN_TLS_ENABLED=true
JAVELIN_TLS_CERT=/certs/prod.crt
JAVELIN_TLS_KEY=/certs/prod.key
JAVELIN_METRICS_ENABLED=true
JAVELIN_AUDIT_ENABLED=true
```

### **Security Hardening**
```bash
# System hardening script
#!/bin/bash

# Create dedicated user
sudo useradd -r -s /bin/false javelin

# Set file permissions
sudo chown -R javelin:javelin /opt/javelin
sudo chmod 750 /opt/javelin
sudo chmod 640 /opt/javelin/config/*

# Configure firewall
sudo ufw allow from 10.0.0.0/8 to any port 7878
sudo ufw deny 7878

# Set resource limits
echo "javelin soft nofile 8192" | sudo tee -a /etc/security/limits.conf
echo "javelin hard nofile 16384" | sudo tee -a /etc/security/limits.conf

# Configure log directory
sudo mkdir -p /var/log/javelin
sudo chown javelin:javelin /var/log/javelin
sudo chmod 750 /var/log/javelin
```

---

## 📝 Deployment Checklist

### **Pre-Deployment**
- [ ] Educational acknowledgment configured (`JAVELIN_LAB_ACK=1`)
- [ ] Strong authentication token generated
- [ ] Network isolation verified
- [ ] Security headers configured (HTTPS deployments)
- [ ] Logging and monitoring configured
- [ ] Backup strategy implemented
- [ ] Incident response procedures documented

### **Post-Deployment**
- [ ] Health check endpoints responding
- [ ] Agent registration successful
- [ ] Mobile interface accessible
- [ ] SSL/TLS certificates valid (if applicable)
- [ ] Monitoring alerts configured
- [ ] User access confirmed
- [ ] Security scan completed

### **Educational Compliance**
- [ ] Clear educational purpose documented
- [ ] Authorized use agreements signed
- [ ] Network isolation verified
- [ ] Data retention policies defined
- [ ] Student/instructor training completed
- [ ] Incident response contacts identified

---

*For development and contribution guidelines, see [Development Guide](DEVELOPMENT.md). For detection and security considerations, see [Detection Guide](DETECTION.md).*