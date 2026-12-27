#!/usr/bin/env bash
# Runs the in-game test of the release jar.
#   ./test.sh                      every version in versions/, JOBS at a time (default 3)
#   ./test.sh 1.21.1 26.4.1        just these
#   ./test.sh 1.21.1@1.21 ...      the 1.21.1 build on Minecraft 1.21 (these run one at a time)
set -uo pipefail
cd "$(dirname "$0")"
MAVEN=https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api
FAILED=0
mkdir -p build

report() { # version-folder game-version gradle-log
  local LOG="versions/$1/build/prodrun/logs/latest.log" N
  N=$(grep -c 'bedrockcreative-test\] OK' "$LOG" 2>/dev/null)
  # A pass needs the task to succeed and the test's very last line to be there.
  if grep -qE "task '?:$1:[A-Za-z]+' \(" "$3" || ! grep -q 'bedrockcreative-test\] ALL PASSED' "$LOG" 2>/dev/null; then
    FAILED=1; echo "$2: FAILED after ${N:-0} checks"
    grep -hE "FAILED:|NoSuch|AssertionError|Caused by" "$LOG" 2>/dev/null | grep -v "authlib\|UnknownHost\|OpenAL\|FileNotFound" | sort -u | head -4
  else
    echo "$2: $N checks OK ($(grep -o 'enabled for Minecraft.*' "$LOG" | head -1))"
  fi
}

SAME=() OTHER=()
for ARG in ${@:-$(ls versions | sort -V)}; do
  if [[ "$ARG" == *@* ]]; then OTHER+=("$ARG"); else SAME+=("$ARG"); fi
done

if [ ${#SAME[@]} -gt 0 ]; then
  for V in "${SAME[@]}"; do rm -rf "versions/$V/build/prodrun" "versions/$V/build/shots"; done
  ./gradlew -q --continue --parallel --max-workers="${JOBS:-3}" $(printf ':%s:prodGameTest ' "${SAME[@]}") > build/test.log 2>&1
  for V in "${SAME[@]}"; do report "$V" "$V" build/test.log; done
fi
for ARG in ${OTHER[@]+"${OTHER[@]}"}; do
  V=${ARG%@*}; ON=${ARG#*@}
  # Another game version needs its own Fabric API build.
  F=$(curl -s "$MAVEN/maven-metadata.xml" | grep -oE "<version>[^<]*\+${ON//./\\.}</version>" | tail -1 | sed 's/<[^>]*>//g')
  G=$(curl -s "$MAVEN/$F/fabric-api-$F.pom" | grep -A1 fabric-client-gametest-api-v1 | sed -n 's/.*<version>\(.*\)<.*/\1/p' | head -1)
  rm -rf "versions/$V/build/prodrun" "versions/$V/build/shots"
  ./gradlew -q ":$V:prodGameTest" "-Pon$V=$ON" "-Pfapi$V=$F" "-Pgtapi$V=$G" > "build/test-$ON.log" 2>&1
  report "$V" "$ON" "build/test-$ON.log"
done
exit $FAILED
