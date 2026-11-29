#!/usr/bin/env bash
# 每日备份：MySQL 全量逻辑备份 + Redis RDB + 用户上传图片。
# 用法：bash scripts/backup.sh    （建议 cron: 0 3 * * * /path/to/scripts/backup.sh >> /var/log/ta-backup.log 2>&1）
set -euo pipefail
cd "$(dirname "$0")/.."

BACKUP_DIR="backups"
TS="$(date +%Y%m%d_%H%M%S)"
mkdir -p "$BACKUP_DIR"

echo "==> 备份 MySQL"
docker compose exec -T mysql sh -c \
  'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers --default-character-set=utf8mb4 "$MYSQL_DATABASE"' \
  > "$BACKUP_DIR/mysql_$TS.sql.tmp"
gzip "$BACKUP_DIR/mysql_$TS.sql.tmp"

echo "==> 备份 Redis（RDB 快照）"
docker compose exec -T redis sh -c 'redis-cli -a "$REDIS_PASSWORD" --rdb -' \
  > "$BACKUP_DIR/redis_$TS.rdb" 2>/dev/null

echo "==> 备份用户上传图片"
docker compose cp backend:/app/uploads "$BACKUP_DIR/uploads_$TS" >/dev/null

echo "==> 清理 7 天前的备份"
find "$BACKUP_DIR" -name 'mysql_*.sql.gz' -mtime +7 -delete
find "$BACKUP_DIR" -name 'redis_*.rdb' -mtime +7 -delete
find "$BACKUP_DIR" -maxdepth 1 -type d -name 'uploads_*' -mtime +7 -exec rm -rf {} +

echo "==> 备份完成：$BACKUP_DIR/*_$TS*"
