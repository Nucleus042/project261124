-- ============================================================
-- 小说分享交流平台 · P3 增量迁移脚本
-- 1. 升级默认 admin 账号为超级管理员（super_admin）
-- 2. 将非管理员用户的积分上限收敛至 3000
-- ============================================================

USE `novel_community`;
SET NAMES utf8mb4;

UPDATE `user`
SET `role` = 'super_admin'
WHERE `username` = 'admin' AND `deleted` = 0;

UPDATE `user`
SET `points` = 3000
WHERE `role` NOT LIKE '%admin%' AND `points` > 3000 AND `deleted` = 0;
