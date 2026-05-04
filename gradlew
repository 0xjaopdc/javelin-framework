#!/bin/bash

# Corrected gradle wrapper
GRADLE_HOME="${HOME}/.gradle-8.10/gradle-8.10"

if [ ! -f "${GRADLE_HOME}/bin/gradle" ]; then
    echo "Gradle 8.10 not found at ${GRADLE_HOME}"
    exit 1
fi

exec "${GRADLE_HOME}/bin/gradle" "$@"