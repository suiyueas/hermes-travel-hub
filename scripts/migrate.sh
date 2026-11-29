#!/usr/bin/env bash
# 已有数据库的增量迁移执行器（不删库、可重复执行）。
# 用法：在仓库根目录执行  bash scripts/migrate.sh
# 原理：扫描 springboot/src/main/resources/db/incremental_*.sql，按文件名排序，
#       跳过 schema_migrations 中已记录的版本；迁移脚本本身必须幂等。
set -euo pipefail
cd "$(dirname "$0")/.."

DB_DIR="springboot/src/main/resources/db"

query() {
  docker compose exec -T mysql sh -c \
    'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" -N -e "$1"' sh "$1"
}

echo "==> 确保 schema_migrations 表存在"
query "CREATE TABLE IF NOT EXISTS schema_migrations (
  version VARCHAR(100) PRIMARY KEY,
  applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  checksum VARCHAR(64) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='已执行的数据库迁移版本';"

applied="$(docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" -N -e "SELECT version FROM schema_migrations"' \
  2>/dev/null || true)"

count=0
for file in "$DB_DIR"/incremental_*.sql; do
  [ -f "$file" ] || continue
  version="$(basename "$file")"
  if grep -Fxq "$version" <<< "$applied"; then
    echo "==> 跳过已执行: $version"
    continue
  fi
  echo "==> 执行迁移: $version"
  docker compose exec -T mysql sh -c \
    'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"' < "$file"
  query "INSERT INTO schema_migrations(version) VALUES('$version');"
  count=$((count + 1))
done

echo "==> 完成，本次执行 $count 个迁移文件"
