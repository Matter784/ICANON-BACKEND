# MySQL for Render (private service + persistent disk).
# Render mounts the disk at /var/lib/mysql; a fresh disk contains "lost+found",
# which stops MySQL from initialising. Keeping the data in a sub-folder avoids that.
FROM mysql:8.4

COPY render.cnf /etc/mysql/conf.d/render.cnf
