#!/usr/bin/env bash
# 恢复 MySQL 备份（危险操作，会覆盖当前数据）。
# 用法：bash scripts/restore.sh backups/mysql_20260101_030000.sql.gz [backups/uploads_20260101_030000]
set -euo pipefail
cd "$(dirname "$0")/.."

DUMP="${1:?用法: bash scripts/restore.sh <mysql备份文件.gz> [上传目录备份]}"
UPLOADS="${2:-}"

if [ ! -f "$DUMP" ]; then
  echo "备份文件不存在: $DUMP" >&2
  exit 1
fi

read -r -p "此操作将覆盖当前数据库，输入 yes 确认: " confirm
if [ "$confirm" != "yes" ]; then
  echo "已取消"
  exit 0
fi

echo "==> 恢复 MySQL"
gunzip -c "$DUMP" | docker compose exec -T mysql sh -c \
  'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'

if [ -n "$UPLOADS" ] && [ -d "$UPLOADS" ]; then
  echo "==> 恢复用户上传图片（覆盖同名文件）"
  docker compose cp "$UPLOADS/." backend:/app/uploads >/dev/null
fi

echo "==> 恢复完成，请立即验证数据并重启后端：docker compose restart backend"
