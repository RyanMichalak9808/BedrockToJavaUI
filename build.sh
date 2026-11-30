#!/usr/bin/env bash
# Builds both version-specific halves and merges them into one jar that runs on 1.21.11 and 26.3.
set -euo pipefail
cd "$(dirname "$0")"
# JDK 25+ is required (Loom 1.19 and Minecraft 26.3 need Java 25)
if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -qE "version \"(2[5-9]|[3-9][0-9])"; then
  JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
fi
export JAVA_HOME
(cd v1_21_11 && ./gradlew --no-daemon -q build)
(cd v26_3 && ./gradlew --no-daemon -q build)
rm -rf build/merge && mkdir -p build/merge dist
(cd build/merge && "$JAVA_HOME/bin/jar" xf ../../v1_21_11/build/libs/bedrockcreative-1.21.11-1.0.4.jar)
mkdir -p build/v26 && (cd build/v26 && rm -rf ./* && "$JAVA_HOME/bin/jar" xf ../../v26_3/build/libs/bedrockcreative-26.3-1.0.4.jar dev/bedrockcreative/v26_3)
cp -r build/v26/dev/bedrockcreative/v26_3 build/merge/dev/bedrockcreative/
rm -f dist/bedrockcreative-1.0.4+mc1.21.11-26.3.jar
(cd build/merge && "$JAVA_HOME/bin/jar" --create --file ../../dist/bedrockcreative-1.0.4+mc1.21.11-26.3.jar --manifest META-INF/MANIFEST.MF -C . .)
echo "Built dist/bedrockcreative-1.0.4+mc1.21.11-26.3.jar"
