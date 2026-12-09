#!/bin/bash

MYSQL_DATABASE="icanon"

mkdir -p /backups

BACKUP_FILE="/backups/latest.sql"

echo "Starting backup..."

/usr/bin/mysqldump --databases "$MYSQL_DATABASE" > "$BACKUP_FILE" 2>> /backups/backup_error.log

if [ -s "$BACKUP_FILE" ]; then
    echo "Backup successful: $BACKUP_FILE"
else
    echo "Backup failed"
fi