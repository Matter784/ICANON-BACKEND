#!/bin/bash

echo "Checking for backup restore..."

until mysqladmin ping -h "localhost" --silent; do
  echo "Waiting for MySQL..."
  sleep 2
done

if [ -f /backups/latest.sql ]; then
  echo "Restoring database from latest.sql..."

  # SAFE restore (DO NOT pre-create DB)
  mysql -u root -p"$MYSQL_ROOT_PASSWORD" icanon < /backups/latest.sql \
    > /backups/restore.log 2>&1

  echo "Restore finished. Exit code: $?"
else
  echo "No backup file found, skipping restore."
fi

exit 0