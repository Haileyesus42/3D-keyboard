#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../backend"
# Load server-only keys from backend/.env. Create it from .env.example.
exec node --env-file-if-exists=.env server.mjs
