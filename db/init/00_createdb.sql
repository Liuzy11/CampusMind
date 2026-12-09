-- CampusMind 数据库初始化脚本 00：创建业务数据库
-- 说明：本脚本由数据库容器首次启动时以超级用户(opengauss)执行（docker-entrypoint-initdb.d 目录）
--       openGauss 5.0，PG 兼容模式，UTF8 编码
DROP DATABASE IF EXISTS campusmind;
CREATE DATABASE campusmind OWNER omm ENCODING 'UTF8' DBCOMPATIBILITY 'PG' TEMPLATE template0;
