FROM mysql:8-debian

# Disable the MySQL repo temporarily so apt-get works
RUN mv /etc/apt/sources.list.d/mysql.list /etc/apt/sources.list.d/mysql.list.disabled || true

# Update and install cron & wget/gnupg
RUN apt-get update && apt-get install -y cron wget gnupg

# Re-enable MySQL repo if you need it
RUN mv /etc/apt/sources.list.d/mysql.list.disabled /etc/apt/sources.list.d/mysql.list || true

# user conf
RUN echo "[client]\nuser=root\npassword=rootpass" > /root/.my.cnf
RUN chmod 600 /root/.my.cnf

# Copy backup script into container
COPY backup.sh /usr/local/bin/backup.sh
RUN chmod +x /usr/local/bin/backup.sh

# Copy restore script into container
COPY restore.sh /usr/local/bin/restore.sh
RUN chmod +x /usr/local/bin/restore.sh

# Add cron job: run backup every hour
RUN echo "MYSQL_ROOT_PASSWORD=$MYSQL_ROOT_PASSWORD" >> /etc/environment
RUN echo "MYSQL_DATABASE=$MYSQL_DATABASE" >> /etc/environment
RUN echo "0 * * * * root /usr/bin/env bash -c '/usr/local/bin/backup.sh' >> /var/log/cron.log 2>&1" > /etc/cron.d/mysql-backup
RUN chmod 0644 /etc/cron.d/mysql-backup
RUN crontab /etc/cron.d/mysql-backup

# Start cron in foreground and MySQL
CMD ["sh", "-c", "cron & docker-entrypoint.sh mysqld & sleep 10 && bash /usr/local/bin/restore.sh; tail -f /dev/null"]