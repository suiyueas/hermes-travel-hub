#!/usr/bin/env bash
# 全量 SQL 迁移执行器（幂等，不删库、可重复执行）。
# 用法：在仓库根目录执行  bash scripts/migrate.sh
# 说明：项目已把所有 SQL 合并为唯一的 springboot/src/main/resources/db/all.sql，
#       本脚本通过 docker compose 在 mysql 容器中执行它。
set -euo pipefail
cd "$(dirname "$0")/.."

SQL_FILE="springboot/src/main/resources/db/all.sql"

echo "==> 确认 mysql 容器可用"
docker compose exec -T mysql mysqladmin ping -uroot -p"$MYSQL_ROOT_PASSWORD" --silent

echo "==> 执行全量脚本: $SQL_FILE"
docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE" --default-character-set=utf8mb4' \
  < "$SQL_FILE"

echo "==> 完成。all.sql 幂等，可安全重复执行。"
