#!/usr/bin/env bash
set -euo pipefail
jar_path=${1:?Usage: verify-artifact.sh JAR EXPECTED_SHA256}
expected=${2:?Supply the SHA-256 from the same remote build job}
[[ "$expected" =~ ^[0-9a-f]{64}$ ]]
test -s "$jar_path"
printf '%s  %s\n' "$expected" "$jar_path" | sha256sum -c -
listing=$(jar tf "$jar_path")
grep -qx 'META-INF/MANIFEST.MF' <<< "$listing"
grep -q '^BOOT-INF/classes/com/quickbite/user_service/UserServiceApplication.class$' <<< "$listing"
grep -q '^BOOT-INF/lib/.*\.jar$' <<< "$listing"
echo 'Executable Spring Boot archive structure and checksum: PASS'
