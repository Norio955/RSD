#!/bin/sh
set -eu

OLD_IFS="$IFS"
IFS=','

for db in $SHARD_DATABASES; do
    echo "Creating database: $db"

    psql -v ON_ERROR_STOP=1 \
         --username "$POSTGRES_USER" \
         --dbname postgres \
         -c "CREATE DATABASE \"$db\";"
done

IFS="$OLD_IFS"