#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" app/src/main/java/dev/sirsips/{Voice,Engine,Library}.java checks/Check.java
java -ea -cp "$out" dev.sirsips.Check
