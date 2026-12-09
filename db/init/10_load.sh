#!/bin/sh
# CampusMind 数据库自动初始化：在 campusmind 库上执行建表与种子数据脚本
# 由数据库容器首次启动时自动运行（docker-entrypoint-initdb.d 目录, 按文件名顺序）
#   00_createdb.sql 先创建 campusmind 库（UTF8 + PG 兼容模式）
#   本脚本随后将 public 模式移交业务用户 omm、授予 SYSADMIN（openGauss 创建函数所需），
#   再以 omm 加载业务对象与种子数据，保证所有数据库对象归属业务用户
set -e
export LD_LIBRARY_PATH=/usr/local/opengauss/lib
GSQL=/usr/local/opengauss/bin/gsql
DIR=/docker-entrypoint-initdb.d
DB=campusmind

echo "== 1. 将 public 模式所有权移交业务用户 omm =="
$GSQL -v ON_ERROR_STOP=1 --username opengauss --password "$GS_PASSWORD" \
      --dbname $DB -c "ALTER SCHEMA public OWNER TO omm;"

echo "== 2. 授予 omm 相应权限（openGauss 创建存储函数需 SYSADMIN）=="
$GSQL -v ON_ERROR_STOP=1 --username opengauss --password "$GS_PASSWORD" \
      --dbname postgres -c "ALTER ROLE omm SYSADMIN CREATEDB;"

echo "== 3. 以 omm 执行 01_schema.sql (建表/视图/函数/触发器/索引) =="
$GSQL -v ON_ERROR_STOP=1 --username omm --password "$GS_PASSWORD" \
      --dbname $DB -f "$DIR/sql/01_schema.sql"

echo "== 4. 以 omm 执行 02_data.sql (种子数据) =="
$GSQL -v ON_ERROR_STOP=1 --username omm --password "$GS_PASSWORD" \
      --dbname $DB -f "$DIR/sql/02_data.sql"

echo "== 数据库初始化完成 =="
