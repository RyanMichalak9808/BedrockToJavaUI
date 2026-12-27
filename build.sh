#!/usr/bin/env bash
# Builds the mod for every Minecraft version in versions/ and merges the results into one jar in
# releases/. Set JOBS to limit how many versions compile at once (default 4).
set -euo pipefail
cd "$(dirname "$0")"
# JDK 25+ is required (Loom 1.19 and Minecraft 26.x need Java 25)
if [ -z "${JAVA_HOME:-}" ] || ! "$JAVA_HOME/bin/java" -version 2>&1 | grep -qE "version \"(2[5-9]|[3-9][0-9])"; then
  JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
fi
export JAVA_HOME

VERSION=$(sed -n 's/^version=//p' gradle.properties)
OUT="releases/bedrockcreative-$VERSION+mc1.20-26.4.jar"
MCS=$(ls versions | sort -V)

./gradlew -q --parallel --max-workers="${JOBS:-4}" $(for V in $MCS; do echo ":$V:assemble"; done)

# The oldest version's jar comes first: its shared classes run on every Java version the mod supports.
rm -rf build/merge && mkdir -p build/merge releases
for V in $MCS; do
  PKG="dev/bedrockcreative/v${V//./_}"
  JAR="$PWD/versions/$V/build/libs/bedrockcreative-$V-$VERSION.jar"
  if [ ! -f build/merge/fabric.mod.json ]; then
    (cd build/merge && "$JAVA_HOME/bin/jar" xf "$JAR")
  else
    (cd build/merge && "$JAVA_HOME/bin/jar" xf "$JAR" "$PKG")
  fi
done
rm -f "$OUT"
(cd build/merge && "$JAVA_HOME/bin/jar" --create --file "../../$OUT" --manifest META-INF/MANIFEST.MF -C . .)
echo "Built $OUT"
