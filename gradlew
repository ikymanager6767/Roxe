#!/bin/sh
# Lightweight wrapper for GitHub Actions. Uses Gradle 8.9 distribution.
set -eu
DIST="$HOME/.gradle/wrapper/dists/gradle-8.9-bin/local"
GRADLE="$DIST/gradle-8.9/bin/gradle"
if [ ! -x "$GRADLE" ]; then
  mkdir -p "$DIST"
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL https://services.gradle.org/distributions/gradle-8.9-bin.zip -o "$DIST/gradle.zip"
  else
    wget -q https://services.gradle.org/distributions/gradle-8.9-bin.zip -O "$DIST/gradle.zip"
  fi
  unzip -q "$DIST/gradle.zip" -d "$DIST"
fi
exec "$GRADLE" "$@"
