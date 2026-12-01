-- ============================================================
-- 小说分享交流平台 · P2 功能增量迁移脚本
-- 适用于已初始化过旧版 schema.sql 的数据库，无损追加 P2 表与二级分类
-- ============================================================

USE `novel_community`;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `user_follow` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `follower_id` bigint unsigned NOT NULL COMMENT '关注者',
  `followee_id` bigint unsigned NOT NULL COMMENT '被关注者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follower_followee` (`follower_id`,`followee_id`),
  KEY `idx_followee` (`followee_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='书友关注';

CREATE TABLE IF NOT EXISTS `private_message` (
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

CREATE TABLE IF NOT EXISTS `notification` (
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

CREATE TABLE IF NOT EXISTS `point_log` (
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

-- 二级子分类（已存在同 ID 则忽略）
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`sort`) VALUES
(9,'硬科幻',1,1),
(10,'太空歌剧',1,2),
(11,'西方奇幻',2,1),
(12,'东方玄幻',2,2),
(13,'社会派推理',5,1),
(14,'架空历史',6,1),
(15,'历史悬疑',6,2),
(16,'现当代文学',8,1),
(17,'外国文学',8,2);
