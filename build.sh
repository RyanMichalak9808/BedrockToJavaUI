#!/usr/bin/env bash
# Builds each version-specific part and merges them into one jar that runs on Minecraft
# 1.21.11, 26.2 and 26.3. The jar is written to releases/.
set -euo pipefail
cd "$(dirname "$0")"
# JDK 25+ is required (Loom 1.19 and Minecraft 26.x need Java 25)
if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -qE "version \"(2[5-9]|[3-9][0-9])"; then
  JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
fi
export JAVA_HOME

VERSION=$(sed -n 's/^version=//p' v1_21_11/gradle.properties)
OUT="releases/bedrockcreative-$VERSION+mc1.21.11-26.2-26.3.jar"

(cd v1_21_11 && ./gradlew --no-daemon -q build)
(cd v26_2 && ./gradlew --no-daemon -q build)
(cd v26_3 && ./gradlew --no-daemon -q build)

# Start from the 1.21.11 jar (it holds fabric.mod.json, the shared classes and the textures),
# then add the 26.2 and 26.3 classes.
rm -rf build/merge build/extra && mkdir -p build/merge build/extra releases
(cd build/merge && "$JAVA_HOME/bin/jar" xf "../../v1_21_11/build/libs/bedrockcreative-1.21.11-$VERSION.jar")
for V in 26.2 26.3; do
  PKG="v${V/./_}"
  (cd build/extra && "$JAVA_HOME/bin/jar" xf "../../$PKG/build/libs/bedrockcreative-$V-$VERSION.jar" "dev/bedrockcreative/$PKG")
  cp -r "build/extra/dev/bedrockcreative/$PKG" build/merge/dev/bedrockcreative/
done
rm -f "$OUT"
(cd build/merge && "$JAVA_HOME/bin/jar" --create --file "../../$OUT" --manifest META-INF/MANIFEST.MF -C . .)
echo "Built $OUT"
