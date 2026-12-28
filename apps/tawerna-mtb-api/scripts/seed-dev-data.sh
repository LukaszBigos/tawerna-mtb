#!/usr/bin/env bash
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
database_container="${POSTGRES_CONTAINER:-tawerna-mtb-db}"
database_user="${POSTGRES_USER:-postgres}"
database_name="${POSTGRES_DB:-tawernamtb}"
seed_file="$repo_root/apps/tawerna-mtb-api/src/main/resources/data.sql"

echo "This replaces all locations and trails in database '$database_name' with sample data."
docker exec -i "$database_container" \
  psql -v ON_ERROR_STOP=1 -U "$database_user" -d "$database_name" < "$seed_file"
