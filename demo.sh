#!/bin/bash

set -e

echo "🎯 JAVELIN DEMO LAUNCHER"
echo "========================"

# Check if JARs exist
if [ ! -f "server/build/libs/javelin-server.jar" ] || [ ! -f "agent/build/libs/javelin-agent.jar" ]; then
    echo "❌ JAR files not found. Building project..."
    ./gradlew clean shadowJar
    echo "✅ Build complete!"
fi

# Generate random token for this session
TOKEN=$(openssl rand -hex 8 2>/dev/null || echo "demo-$(date +%s)")

echo "🚀 Starting demo with token: $TOKEN"
echo ""

# Start server in background
echo "📡 Starting C2 server..."
export JAVELIN_AUTH_TOKEN="$TOKEN"
java -jar server/build/libs/javelin-server.jar &
SERVER_PID=$!

# Wait for server to be ready and tunnel to be created
echo "⏳ Waiting for tunnel creation..."
sleep 8

echo ""
echo "🔗 Server should now be accessible via tunnel URL above"
echo ""
echo "🤖 Starting agent (the 'backdoor')..."
echo ""

# Start agent
export JAVELIN_LAB_ACK=1
export JAVELIN_AUTH_TOKEN="$TOKEN"
java -jar agent/build/libs/javelin-agent.jar &
AGENT_PID=$!

# Cleanup function
cleanup() {
    echo ""
    echo "🛑 Shutting down demo..."
    kill $SERVER_PID $AGENT_PID 2>/dev/null || true
    echo "✅ Demo stopped"
}

# Set trap for cleanup
trap cleanup EXIT INT TERM

echo ""
echo "📱 Demo running! Open the tunnel URL on your phone to control the agent."
echo "🛑 Press Ctrl+C to stop"
echo ""

# Keep script running
wait