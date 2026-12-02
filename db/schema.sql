-- ============================================================
-- 小说分享交流平台 · 数据库结构（DDL）
-- 依据：docs/数据库设计.md，库名按 docs/项目运行环境信息.md 建议统一为 novel_community
-- 字符集：utf8mb4 / utf8mb4_unicode_ci
-- 说明：平台只存书籍元数据与外链，不存小说正文
-- ============================================================

CREATE DATABASE IF NOT EXISTS `novel_community`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `novel_community`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ------------------------------------------------------------
-- 用户表
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL COMMENT '登录账号，唯一',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 加密后密码',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像地址',
  `bio` varchar(500) DEFAULT NULL COMMENT '个人简介',
  `role` varchar(50) NOT NULL DEFAULT 'user' COMMENT '角色：user/admin/super_admin',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
  `points` int NOT NULL DEFAULT 0 COMMENT '积分（FR-708 预留）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ------------------------------------------------------------
-- 书籍分类
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `parent_id` bigint unsigned NOT NULL DEFAULT 0 COMMENT '父级分类，0 为顶层',
  `sort` int NOT NULL DEFAULT 0,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书籍分类';

-- ------------------------------------------------------------
-- 书籍表（仅元数据，不含正文）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `book`;
CREATE TABLE `book` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `title` varchar(150) NOT NULL COMMENT '书名',
  `author` varchar(100) NOT NULL COMMENT '作者（元数据字段，非用户角色）',
  `intro` text COMMENT '简介',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面地址',
  `category_id` bigint unsigned DEFAULT NULL,
  `source_url` varchar(500) DEFAULT NULL COMMENT '来源链接，仅跳转不代理正文',
  `avg_score` decimal(2,1) NOT NULL DEFAULT 0.0 COMMENT '派生属性：平均评分',
  `mark_count` int NOT NULL DEFAULT 0 COMMENT '派生属性：标记人数',
  `review_count` int NOT NULL DEFAULT 0 COMMENT '派生属性：书评数',
  `submitter_id` bigint unsigned DEFAULT NULL COMMENT '提交人（推荐入库时记录）',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1 上架 0 下架',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_title` (`title`),
  KEY `idx_author` (`author`),
  KEY `idx_category` (`category_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书籍元数据';

-- ------------------------------------------------------------
-- 书籍标记（想读/在读/读过）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `book_mark`;
CREATE TABLE `book_mark` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL,
  `book_id` bigint unsigned NOT NULL,
  `status` tinyint NOT NULL COMMENT '1 想读 2 在读 3 读过',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_book` (`user_id`,`book_id`),
  KEY `idx_book_status` (`book_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书籍标记';

-- ------------------------------------------------------------
-- 书评
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL,
  `book_id` bigint unsigned NOT NULL,
  `score` tinyint NOT NULL COMMENT '评分 1-5',
  `content` text NOT NULL COMMENT '书评内容',
  `like_count` int NOT NULL DEFAULT 0 COMMENT '派生属性：点赞数',
  `reply_count` int NOT NULL DEFAULT 0 COMMENT '派生属性：回复数',
  `featured` tinyint NOT NULL DEFAULT 0 COMMENT '是否加精',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1 正常 0 待审/隐藏',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_book` (`book_id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书评';

-- ------------------------------------------------------------
-- 书评点赞
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `review_like`;
CREATE TABLE `review_like` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `review_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_user` (`review_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书评点赞';

-- ------------------------------------------------------------
-- 书评回复（P1，FR-404 扩展）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `review_reply`;
CREATE TABLE `review_reply` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `review_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `parent_id` bigint unsigned NOT NULL DEFAULT 0 COMMENT '楼中楼父回复，0 为顶层',
  `content` varchar(1000) NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_review` (`review_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书评回复';

-- ------------------------------------------------------------
-- 书单
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `book_list`;
CREATE TABLE `book_list` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL COMMENT '创建者',
  `title` varchar(100) NOT NULL,
  `description` varchar(500) DEFAULT NULL,
  `is_public` tinyint NOT NULL DEFAULT 1 COMMENT '1 公开 0 私密',
  `subscribe_count` int NOT NULL DEFAULT 0 COMMENT '派生属性：订阅数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_public` (`is_public`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书单';

-- ------------------------------------------------------------
-- 书单条目（书单与书籍多对多，弱实体）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `book_list_item`;
CREATE TABLE `book_list_item` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `list_id` bigint unsigned NOT NULL,
  `book_id` bigint unsigned NOT NULL,
  `sort` int NOT NULL DEFAULT 0,
  `note` varchar(255) DEFAULT NULL COMMENT '推荐语',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_list_book` (`list_id`,`book_id`),
  KEY `idx_book` (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书单条目';

-- ------------------------------------------------------------
-- 书单订阅（P1，FR-503）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `book_list_subscribe`;
CREATE TABLE `book_list_subscribe` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `list_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_list_user` (`list_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书单订阅';

-- ------------------------------------------------------------
-- 书籍推荐（FR-601~604）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `recommend`;
CREATE TABLE `recommend` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL COMMENT '推荐人',
  `title` varchar(150) NOT NULL,
  `author` varchar(100) NOT NULL,
  `intro` text,
  `cover` varchar(255) DEFAULT NULL,
  `source_url` varchar(500) DEFAULT NULL,
  `category_id` bigint unsigned DEFAULT NULL,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0 待审 1 通过 2 驳回',
  `reject_reason` varchar(255) DEFAULT NULL COMMENT '驳回理由',
  `book_id` bigint unsigned DEFAULT NULL COMMENT '审核通过后生成的书籍 id',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_title_author` (`title`,`author`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书籍推荐';

-- ------------------------------------------------------------
-- 论坛板块
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `forum_board`;
CREATE TABLE `forum_board` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `name` varchar(50) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `sort` int NOT NULL DEFAULT 0,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论坛板块';

-- ------------------------------------------------------------
-- 帖子
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `post`;
CREATE TABLE `post` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `board_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `title` varchar(150) NOT NULL,
  `content` text NOT NULL,
  `like_count` int NOT NULL DEFAULT 0,
  `reply_count` int NOT NULL DEFAULT 0 COMMENT '派生属性：回复数',
  `view_count` int NOT NULL DEFAULT 0 COMMENT '浏览数',
  `featured` tinyint NOT NULL DEFAULT 0 COMMENT '加精',
  `top` tinyint NOT NULL DEFAULT 0 COMMENT '置顶',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1 正常 0 待审/隐藏',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_board` (`board_id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_top_time` (`top`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论坛帖子';

-- ------------------------------------------------------------
-- 帖子回复
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `reply`;
CREATE TABLE `reply` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `post_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `parent_id` bigint unsigned NOT NULL DEFAULT 0 COMMENT '楼中楼父回复，0 为顶层',
  `content` text NOT NULL,
  `like_count` int NOT NULL DEFAULT 0,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子回复';

-- ------------------------------------------------------------
-- 帖子点赞（P1，配合帖子 like_count）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `post_like`;
CREATE TABLE `post_like` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `post_id` bigint unsigned NOT NULL,
  `user_id` bigint unsigned NOT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_user` (`post_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子点赞';

-- ------------------------------------------------------------
-- 举报（目标多态：review / book_list / post）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `report`;
CREATE TABLE `report` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `reporter_id` bigint unsigned NOT NULL COMMENT '举报人',
  `target_type` varchar(20) NOT NULL COMMENT 'review/book_list/post',
  `target_id` bigint unsigned NOT NULL,
  `reason` varchar(255) NOT NULL,
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0 待处理 1 已处理 2 已驳回',
  `handle_result` varchar(255) DEFAULT NULL,
  `handler_id` bigint unsigned DEFAULT NULL,
  `handle_time` datetime DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报';

-- ------------------------------------------------------------
-- 公告与轮播图（FR-803）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `notice`;
CREATE TABLE `notice` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `title` varchar(100) NOT NULL,
  `content` text,
  `type` tinyint NOT NULL DEFAULT 1 COMMENT '1 公告 2 轮播图',
  `image` varchar(255) DEFAULT NULL,
  `sort` int NOT NULL DEFAULT 0,
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1 显示 0 隐藏',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_type_status` (`type`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告与轮播图';

-- ------------------------------------------------------------
-- 管理操作日志（9.8 规则：管理操作可追溯）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `admin_id` bigint unsigned NOT NULL,
  `module` varchar(50) NOT NULL COMMENT '模块：book/recommend/report/user/content/board/notice',
  `action` varchar(100) NOT NULL COMMENT '操作动作',
  `target_type` varchar(20) DEFAULT NULL,
  `target_id` bigint unsigned DEFAULT NULL,
  `detail` varchar(500) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_admin_time` (`admin_id`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理操作日志';

-- ------------------------------------------------------------
-- 书友关注（P2，FR-706，物理删除）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `user_follow`;
CREATE TABLE `user_follow` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `follower_id` bigint unsigned NOT NULL COMMENT '关注者',
  `followee_id` bigint unsigned NOT NULL COMMENT '被关注者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follower_followee` (`follower_id`,`followee_id`),
  KEY `idx_followee` (`followee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书友关注';

-- ------------------------------------------------------------
-- 书友私信（P2，FR-707，物理表）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `private_message`;
CREATE TABLE `private_message` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `sender_id` bigint unsigned NOT NULL,
  `receiver_id` bigint unsigned NOT NULL,
  `content` varchar(1000) NOT NULL,
  `is_read` tinyint NOT NULL DEFAULT 0 COMMENT '0 未读 1 已读',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_pair_time` (`sender_id`,`receiver_id`,`create_time`),
  KEY `idx_receiver_read` (`receiver_id`,`is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书友私信';

-- ------------------------------------------------------------
-- 系统站内通知（P2，FR-707，物理表）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL COMMENT '接收用户',
  `actor_id` bigint unsigned DEFAULT NULL COMMENT '触发者用户id',
  `type` varchar(30) NOT NULL COMMENT 'review_reply/post_reply/review_like/post_like/follow/recommend/report/system',
  `title` varchar(120) NOT NULL,
  `content` varchar(500) DEFAULT NULL,
  `target_type` varchar(30) DEFAULT NULL COMMENT 'book/post/book_list/user/recommend/report',
  `target_id` bigint unsigned DEFAULT NULL,
  `is_read` tinyint NOT NULL DEFAULT 0 COMMENT '0 未读 1 已读',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_read_time` (`user_id`,`is_read`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知';

-- ------------------------------------------------------------
-- 积分流水（P2，FR-708，物理表）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS `point_log`;
CREATE TABLE `point_log` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint unsigned NOT NULL,
  `action` varchar(50) NOT NULL COMMENT 'review/review_featured/booklist/post/recommend_approved',
  `delta` int NOT NULL COMMENT '积分变动值',
  `balance` int NOT NULL COMMENT '变动后余额',
  `ref_type` varchar(30) DEFAULT NULL,
  `ref_id` bigint unsigned DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`,`create_time`),
  KEY `idx_user_action_ref` (`user_id`,`action`,`ref_type`,`ref_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户积分流水';

SET FOREIGN_KEY_CHECKS = 1;
