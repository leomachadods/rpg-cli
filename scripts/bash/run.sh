#!/usr/bin/env bash
set -euo pipefail
project_dir="$(cd "$(dirname "$0")/../.." && pwd)"
exec "$project_dir/gradlew" -p "$project_dir" :terminal:run "$@"
