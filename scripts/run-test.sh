#!/bin/sh
set -eu
build_dir="$(mktemp -d)"
trap 'rm -rf "$build_dir"' EXIT
javac -d "$build_dir" src/legaltech/*.java
java -cp "$build_dir" legaltech.TenantKeyWorkflowTest
