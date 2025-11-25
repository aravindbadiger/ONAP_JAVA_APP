#!/bin/bash
set -e

# Wait for MySQL to be ready
echo "Waiting for MySQL to be ready..."
until mysql -h localhost -u root -p"${MYSQL_ROOT_PASSWORD}" -e "SELECT 1" &> /dev/null; do
  echo "MySQL is unavailable - sleeping"
  sleep 2
done

echo "MySQL is up - executing schema initialization"

# Create user and grant permissions
mysql -h localhost -u root -p"${MYSQL_ROOT_PASSWORD}" <<-EOSQL
    CREATE DATABASE IF NOT EXISTS telecom_sla CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
    CREATE USER IF NOT EXISTS 'telecom_user'@'%' IDENTIFIED BY 'telecom_pass';
    GRANT ALL PRIVILEGES ON telecom_sla.* TO 'telecom_user'@'%';
    FLUSH PRIVILEGES;
EOSQL

# Execute schema file
if [ -f /docker-entrypoint-initdb.d/schema.sql ]; then
    echo "Executing schema.sql..."
    mysql -h localhost -u telecom_user -ptelecom_pass telecom_sla < /docker-entrypoint-initdb.d/schema.sql
fi

echo "Database initialization completed successfully"
