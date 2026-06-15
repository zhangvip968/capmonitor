-- Prometheus 指标库 & 区域字典 & XXL-JOB 初始化脚本（MySQL 8.x）
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------------
-- Prometheus 指标库
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `prom_metric_lib`;

CREATE TABLE `prom_metric_lib` (
                                   `id`              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                                   `region`          VARCHAR(64)   NOT NULL COMMENT '网省编码 all-全网',
                                   `metric_name`     VARCHAR(128)  NOT NULL COMMENT '指标英文名称',
                                   `metric_chn_name` VARCHAR(255)  NOT NULL DEFAULT '' COMMENT '指标中文名称',
                                   `promql`          VARCHAR(2048) NOT NULL COMMENT 'Prometheus查询语句',
                                   `unit`            VARCHAR(32)   NOT NULL DEFAULT '' COMMENT '单位 %、ms、MB等',
                                   `metric_type`     VARCHAR(32)   NOT NULL DEFAULT 'gauge' COMMENT '指标类型',
                                   `business_domain` VARCHAR(64)   NOT NULL DEFAULT '' COMMENT '业务域',
                                   `level`           VARCHAR(32)   NOT NULL DEFAULT 'province' COMMENT '级别',
                                   `labels`          JSON          NULL COMMENT '默认标签',
                                   `hq_metric_code`  VARCHAR(64)   NOT NULL DEFAULT '' COMMENT '总部指标编码',
                                   `label_name_map`  JSON          NULL COMMENT '标签名称映射，如{"instance":"实例","job":"任务"}',
                                   `status`          TINYINT       NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
                                   `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                   `update_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                   PRIMARY KEY (`id`),
                                   UNIQUE KEY `uk_region_metric` (`region`, `metric_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Prometheus指标库表';


-- cap.system_param definition

CREATE TABLE `system_param` (
                                `code` varchar(255) NOT NULL,
                                `name` varchar(255) DEFAULT NULL,
                                `value` varchar(255) DEFAULT NULL,
                                `unit` varchar(255) DEFAULT NULL,
                                `description` varchar(255) DEFAULT NULL,
                                `min_value` int DEFAULT NULL,
                                `max_value` int DEFAULT NULL,
                                PRIMARY KEY (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
-- ---------------------------------------------------------------------------
-- 区域/网省字典
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `prom_region`;

CREATE TABLE `prom_region` (
                               `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
                               `region_code` VARCHAR(64)  NOT NULL COMMENT '区域编码',
                               `region_name` VARCHAR(128) NOT NULL COMMENT '区域名称',
                               `parent_code` VARCHAR(64)  NULL DEFAULT NULL COMMENT '父级编码',
                               `level`       TINYINT      NOT NULL COMMENT '1-总部 2-省 3-市',
                               `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序',
                               `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
                               `remark`      VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
                               `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                               `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                               PRIMARY KEY (`id`),
                               UNIQUE KEY `uk_region_code` (`region_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='区域/网省字典表';

INSERT INTO `prom_region` (`region_code`, `region_name`, `parent_code`, `level`, `sort`) VALUES
                                                                                             ('1', '全网', NULL, 1, 0),
                                                                                             ('110000', '北京市', 'all', 2, 1),
                                                                                             ('120000', '天津市', 'all', 2, 2),
                                                                                             ('130000', '河北省', 'all', 2, 3),
                                                                                             ('140000', '山西省', 'all', 2, 4),
                                                                                             ('150000', '内蒙古自治区', 'all', 2, 5),
                                                                                             ('210000', '辽宁省', 'all', 2, 6),
                                                                                             ('220000', '吉林省', 'all', 2, 7),
                                                                                             ('230000', '黑龙江省', 'all', 2, 8),
                                                                                             ('310000', '上海市', 'all', 2, 9),
                                                                                             ('320000', '江苏省', 'all', 2, 10),
                                                                                             ('330000', '浙江省', 'all', 2, 11),
                                                                                             ('340000', '安徽省', 'all', 2, 12),
                                                                                             ('350000', '福建省', 'all', 2, 13),
                                                                                             ('360000', '江西省', 'all', 2, 14),
                                                                                             ('370000', '山东省', 'all', 2, 15),
                                                                                             ('410000', '河南省', 'all', 2, 16),
                                                                                             ('420000', '湖北省', 'all', 2, 17),
                                                                                             ('430000', '湖南省', 'all', 2, 18),
                                                                                             ('440000', '广东省', 'all', 2, 19),
                                                                                             ('450000', '广西壮族自治区', 'all', 2, 20),
                                                                                             ('460000', '海南省', 'all', 2, 21),
                                                                                             ('500000', '重庆市', 'all', 2, 22),
                                                                                             ('510000', '四川省', 'all', 2, 23),
                                                                                             ('520000', '贵州省', 'all', 2, 24),
                                                                                             ('530000', '云南省', 'all', 2, 25),
                                                                                             ('540000', '西藏自治区', 'all', 2, 26),
                                                                                             ('610000', '陕西省', 'all', 2, 27),
                                                                                             ('620000', '甘肃省', 'all', 2, 28),
                                                                                             ('630000', '青海省', 'all', 2, 29),
                                                                                             ('640000', '宁夏回族自治区', 'all', 2, 30),
                                                                                             ('650000', '新疆维吾尔自治区', 'all', 2, 31),
                                                                                             ('710000', '台湾省', 'all', 2, 32),
                                                                                             ('810000', '香港特别行政区', 'all', 2, 33),
                                                                                             ('820000', '澳门特别行政区', 'all', 2, 34);

-- ---------------------------------------------------------------------------
-- XXL-JOB
-- ---------------------------------------------------------------------------
DROP TABLE IF EXISTS `xxl_job_log_report`;
DROP TABLE IF EXISTS `xxl_job_log_glue`;
DROP TABLE IF EXISTS `xxl_job_log`;
DROP TABLE IF EXISTS `xxl_job_info`;
DROP TABLE IF EXISTS `xxl_job_registry`;
DROP TABLE IF EXISTS `xxl_job_group`;
DROP TABLE IF EXISTS `xxl_job_user`;
DROP TABLE IF EXISTS `xxl_job_lock`;

CREATE TABLE `xxl_job_group` (
                                 `id`           INT         NOT NULL AUTO_INCREMENT,
                                 `app_name`     VARCHAR(64) NOT NULL COMMENT '执行器AppName',
                                 `title`        VARCHAR(12) NOT NULL COMMENT '执行器名称',
                                 `address_type` TINYINT     NOT NULL DEFAULT 0 COMMENT '0=自动注册 1=手动录入',
                                 `address_list` TEXT        NULL COMMENT '执行器地址列表',
                                 `update_time`  DATETIME    NULL DEFAULT NULL,
                                 PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 任务组';

CREATE TABLE `xxl_job_info` (
                                `id`                        INT          NOT NULL AUTO_INCREMENT,
                                `job_group`                 INT          NOT NULL COMMENT '执行器主键ID',
                                `job_desc`                  VARCHAR(255) NOT NULL COMMENT '任务描述',
                                `add_time`                  DATETIME     NULL DEFAULT NULL,
                                `update_time`               DATETIME     NULL DEFAULT NULL,
                                `author`                    VARCHAR(30)  NULL DEFAULT NULL,
                                `alarm_email`               VARCHAR(255) NULL DEFAULT NULL,
                                `schedule_type`             VARCHAR(50)  NOT NULL DEFAULT 'NONE',
                                `schedule_conf`             VARCHAR(128) NULL DEFAULT NULL,
                                `misfire_strategy`          TINYINT      NOT NULL DEFAULT 3,
                                `executor_route_strategy`   VARCHAR(50)  NULL DEFAULT NULL,
                                `executor_handler`          VARCHAR(255) NULL DEFAULT NULL,
                                `executor_param`            TEXT         NULL,
                                `executor_block_strategy`   VARCHAR(50)  NULL DEFAULT NULL,
                                `executor_timeout`          INT          NOT NULL DEFAULT 0,
                                `executor_fail_retry_count` INT          NOT NULL DEFAULT 0,
                                `glue_type`                 VARCHAR(50)  NULL DEFAULT NULL,
                                `glue_source`               MEDIUMTEXT   NULL,
                                `glue_remark`               VARCHAR(128) NULL DEFAULT NULL,
                                `glue_updatetime`           DATETIME     NULL DEFAULT NULL,
                                `child_jobid`               VARCHAR(255) NULL DEFAULT NULL,
                                `trigger_status`            TINYINT      NOT NULL DEFAULT 0,
                                `trigger_last_time`         BIGINT       NOT NULL DEFAULT 0,
                                `trigger_next_time`         BIGINT       NOT NULL DEFAULT 0,
                                PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 任务信息';

CREATE TABLE `xxl_job_registry` (
                                    `id`             INT          NOT NULL AUTO_INCREMENT,
                                    `registry_group` VARCHAR(50)  NOT NULL,
                                    `registry_key`   VARCHAR(255) NOT NULL,
                                    `registry_value` VARCHAR(255) NOT NULL,
                                    `update_time`    DATETIME     NULL DEFAULT NULL,
                                    PRIMARY KEY (`id`),
                                    KEY `idx_registry_group_key` (`registry_group`, `registry_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 执行器注册';

CREATE TABLE `xxl_job_log` (
                               `id`                        BIGINT       NOT NULL AUTO_INCREMENT,
                               `job_group`                 INT          NOT NULL,
                               `job_id`                    INT          NOT NULL,
                               `executor_address`          VARCHAR(255) NULL DEFAULT NULL,
                               `executor_handler`          VARCHAR(255) NULL DEFAULT NULL,
                               `executor_param`            TEXT         NULL,
                               `executor_sharding_param`   VARCHAR(20)  NULL DEFAULT NULL,
                               `executor_fail_retry_count` INT          NOT NULL DEFAULT 0,
                               `trigger_time`              DATETIME     NULL DEFAULT NULL,
                               `trigger_code`              INT          NOT NULL,
                               `trigger_msg`               TEXT         NULL,
                               `handle_time`               DATETIME     NULL DEFAULT NULL,
                               `handle_code`               INT          NOT NULL,
                               `handle_msg`                TEXT         NULL,
                               `alarm_status`              TINYINT      NOT NULL DEFAULT 0,
                               PRIMARY KEY (`id`),
                               KEY `idx_job_group_job_id` (`job_group`, `job_id`),
                               KEY `idx_trigger_time` (`trigger_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 调度日志';

CREATE TABLE `xxl_job_log_report` (
                                      `id`            INT      NOT NULL AUTO_INCREMENT,
                                      `trigger_day`   DATETIME NOT NULL,
                                      `running_count` INT      NOT NULL DEFAULT 0,
                                      `suc_count`     INT      NOT NULL DEFAULT 0,
                                      `fail_count`    INT      NOT NULL DEFAULT 0,
                                      `update_time`   DATETIME NOT NULL,
                                      PRIMARY KEY (`id`),
                                      UNIQUE KEY `uk_trigger_day` (`trigger_day`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 日志报表';

CREATE TABLE `xxl_job_log_glue` (
                                    `id`          INT          NOT NULL AUTO_INCREMENT,
                                    `job_id`      INT          NOT NULL,
                                    `glue_source` MEDIUMTEXT   NULL,
                                    `glue_remark` VARCHAR(128) NOT NULL,
                                    `add_time`    DATETIME     NULL DEFAULT NULL,
                                    `update_time` DATETIME     NULL DEFAULT NULL,
                                    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB GLUE日志';

CREATE TABLE `xxl_job_user` (
                                `id`         INT         NOT NULL AUTO_INCREMENT,
                                `username`   VARCHAR(50) NOT NULL,
                                `password`   VARCHAR(50) NOT NULL COMMENT 'MD5密码',
                                `role`       TINYINT     NOT NULL COMMENT '0-普通用户 1-管理员',
                                `permission` VARCHAR(255) NULL DEFAULT NULL,
                                PRIMARY KEY (`id`),
                                UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 用户';

CREATE TABLE `xxl_job_lock` (
                                `lock_name` VARCHAR(50) NOT NULL,
                                PRIMARY KEY (`lock_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='XXL-JOB 调度锁';

INSERT INTO `xxl_job_user` (`username`, `password`, `role`, `permission`)
VALUES ('admin', 'e10adc3949ba59abbe56e057f20f883e', 1, NULL);

INSERT INTO `xxl_job_lock` (`lock_name`) VALUES ('schedule_lock');

SET FOREIGN_KEY_CHECKS = 1;