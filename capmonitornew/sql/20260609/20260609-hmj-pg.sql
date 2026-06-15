CREATE TABLE prom_metric_lib (
                                 id BIGSERIAL PRIMARY KEY,
                                 region VARCHAR(64) NOT NULL,
                                 metric_name VARCHAR(128) NOT NULL,
                                 metric_chn_name VARCHAR(255) DEFAULT '',
                                 promql VARCHAR(2048) NOT NULL,
                                 unit VARCHAR(32) DEFAULT '',
                                 metric_type VARCHAR(32) DEFAULT 'gauge',
                                 business_domain VARCHAR(64) DEFAULT '',
                                 level VARCHAR(32) DEFAULT 'province',
                                 labels JSONB DEFAULT NULL,
                                 status SMALLINT NOT NULL DEFAULT 1,
                                 create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                 update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                 UNIQUE (region, metric_name)
);

-- 注释
COMMENT ON COLUMN prom_metric_lib.id IS '主键ID';
COMMENT ON COLUMN prom_metric_lib.region IS '网省编码 all-全网';
COMMENT ON COLUMN prom_metric_lib.metric_name IS '指标英文名称';
COMMENT ON COLUMN prom_metric_lib.metric_chn_name IS '指标中文名称';
COMMENT ON COLUMN prom_metric_lib.promql IS 'prometheus查询语句';
COMMENT ON COLUMN prom_metric_lib.unit IS '单位 %、ms、MB等';
COMMENT ON COLUMN prom_metric_lib.metric_type IS '指标类型';
COMMENT ON COLUMN prom_metric_lib.business_domain IS '业务域';
COMMENT ON COLUMN prom_metric_lib.level IS '级别';
COMMENT ON COLUMN prom_metric_lib.labels IS '默认标签';
COMMENT ON COLUMN prom_metric_lib.status IS '1启用 0禁用';
COMMENT ON COLUMN prom_metric_lib.create_time IS '创建时间';
COMMENT ON COLUMN prom_metric_lib.update_time IS '更新时间';
COMMENT ON TABLE prom_metric_lib IS 'Prometheus指标库表';

-- 自动更新时间触发器
CREATE OR REPLACE FUNCTION update_timestamp()
RETURNS TRIGGER AS $$
BEGIN
    NEW.update_time = CURRENT_TIMESTAMP;
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_prom_metric_lib_update_time
    BEFORE UPDATE ON prom_metric_lib
    FOR EACH ROW
    EXECUTE FUNCTION update_timestamp();


CREATE TABLE prom_region (
                             id BIGSERIAL PRIMARY KEY,
                             region_code VARCHAR(64) NOT NULL UNIQUE,
                             region_name VARCHAR(128) NOT NULL,
                             parent_code VARCHAR(64) DEFAULT NULL,
                             level SMALLINT NOT NULL,
                             sort INT DEFAULT 0,
                             status SMALLINT DEFAULT 1,
                             remark VARCHAR(255) DEFAULT '',
                             create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                             update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 注释（PG 标准写法）
COMMENT ON COLUMN prom_region.id IS '主键ID';
COMMENT ON COLUMN prom_region.region_code IS '区域编码';
COMMENT ON COLUMN prom_region.region_name IS '区域名称';
COMMENT ON COLUMN prom_region.parent_code IS '父级编码';
COMMENT ON COLUMN prom_region.level IS '1-总部 2-省 3-市';
COMMENT ON COLUMN prom_region.status IS '1启用 0禁用';
COMMENT ON COLUMN prom_region.remark IS '备注';
COMMENT ON COLUMN prom_region.create_time IS '创建时间';
COMMENT ON COLUMN prom_region.update_time IS '更新时间';
COMMENT ON TABLE prom_region IS '区域/网省字典表';

-- 触发器
CREATE TRIGGER trigger_prom_region_update_time
    BEFORE UPDATE ON prom_region
    FOR EACH ROW
    EXECUTE FUNCTION update_timestamp();




INSERT INTO prom_region (region_code, region_name, parent_code, level, sort) VALUES
                                                                                 ('1','全网',NULL,1,0),
                                                                                 ('110000','北京市','all',2,1),
                                                                                 ('120000','天津市','all',2,2),
                                                                                 ('130000','河北省','all',2,3),
                                                                                 ('140000','山西省','all',2,4),
                                                                                 ('150000','内蒙古自治区','all',2,5),
                                                                                 ('210000','辽宁省','all',2,6),
                                                                                 ('220000','吉林省','all',2,7),
                                                                                 ('230000','黑龙江省','all',2,8),
                                                                                 ('310000','上海市','all',2,9),
                                                                                 ('320000','江苏省','all',2,10),
                                                                                 ('330000','浙江省','all',2,11),
                                                                                 ('340000','安徽省','all',2,12),
                                                                                 ('350000','福建省','all',2,13),
                                                                                 ('360000','江西省','all',2,14),
                                                                                 ('370000','山东省','all',2,15),
                                                                                 ('410000','河南省','all',2,16),
                                                                                 ('420000','湖北省','all',2,17),
                                                                                 ('430000','湖南省','all',2,18),
                                                                                 ('440000','广东省','all',2,19),
                                                                                 ('450000','广西壮族自治区','all',2,20),
                                                                                 ('460000','海南省','all',2,21),
                                                                                 ('500000','重庆市','all',2,22),
                                                                                 ('510000','四川省','all',2,23),
                                                                                 ('520000','贵州省','all',2,24),
                                                                                 ('530000','云南省','all',2,25),
                                                                                 ('540000','西藏自治区','all',2,26),
                                                                                 ('610000','陕西省','all',2,27),
                                                                                 ('620000','甘肃省','all',2,28),
                                                                                 ('630000','青海省','all',2,29),
                                                                                 ('640000','宁夏回族自治区','all',2,30),
                                                                                 ('650000','新疆维吾尔自治区','all',2,31),
                                                                                 ('710000','台湾省','all',2,32),
                                                                                 ('810000','香港特别行政区','all',2,33),
                                                                                 ('820000','澳门特别行政区','all',2,34);


-- 添加总部指标编码字段
ALTER TABLE prom_metric_lib
    ADD COLUMN IF NOT EXISTS hq_metric_code VARCHAR(64) NOT NULL DEFAULT '';
-- 添加字段注释
COMMENT ON COLUMN prom_metric_lib.hq_metric_code IS '总部指标编码';

-- 添加标签名称映射字段
ALTER TABLE prom_metric_lib
    ADD COLUMN IF NOT EXISTS label_name_map JSONB DEFAULT NULL;
-- 添加字段注释
COMMENT ON COLUMN prom_metric_lib.label_name_map IS '标签名称映射，如{"instance":"实例","job":"任务"}，将标签key替换为中文显示名';



-- XXL-JOB PostgreSQL 完整初始化脚本
DROP TABLE IF EXISTS xxl_job_log_report;
DROP TABLE IF EXISTS xxl_job_log_glue;
DROP TABLE IF EXISTS xxl_job_log;
DROP TABLE IF EXISTS xxl_job_info;
DROP TABLE IF EXISTS xxl_job_registry;
DROP TABLE IF EXISTS xxl_job_group;
DROP TABLE IF EXISTS xxl_job_user;
DROP TABLE IF EXISTS xxl_job_lock;

-- 任务组
CREATE TABLE xxl_job_group (
                               id SERIAL PRIMARY KEY,
                               app_name VARCHAR(64) NOT NULL,
                               title VARCHAR(12) NOT NULL,
                               address_type INT2 NOT NULL DEFAULT 0,
                               address_list TEXT,
                               update_time TIMESTAMP
);

-- 任务信息
CREATE TABLE xxl_job_info (
                              id SERIAL PRIMARY KEY,
                              job_group INT NOT NULL,
                              job_desc VARCHAR(255) NOT NULL,
                              add_time TIMESTAMP,
                              update_time TIMESTAMP,
                              author VARCHAR(30),
                              alarm_email VARCHAR(255),
                              schedule_type VARCHAR(50) NOT NULL DEFAULT 'NONE',
                              schedule_conf VARCHAR(128),
                              misfire_strategy INT2 NOT NULL DEFAULT 3,
                              executor_route_strategy VARCHAR(50),
                              executor_handler VARCHAR(255),
                              executor_param TEXT,
                              executor_block_strategy VARCHAR(50),
                              executor_timeout INT NOT NULL DEFAULT 0,
                              executor_fail_retry_count INT NOT NULL DEFAULT 0,
                              glue_type VARCHAR(50),
                              glue_source TEXT,
                              glue_remark VARCHAR(128),
                              glue_updatetime TIMESTAMP,
                              child_jobid VARCHAR(255),
                              trigger_status INT2 NOT NULL DEFAULT 0,
                              trigger_last_time INT8 NOT NULL DEFAULT 0,
                              trigger_next_time INT8 NOT NULL DEFAULT 0
);

-- 执行器注册
CREATE TABLE xxl_job_registry (
                                  id SERIAL PRIMARY KEY,
                                  registry_group VARCHAR(50) NOT NULL,
                                  registry_key VARCHAR(255) NOT NULL,
                                  registry_value VARCHAR(255) NOT NULL,
                                  update_time TIMESTAMP
);

-- 日志
CREATE TABLE xxl_job_log (
                             id SERIAL PRIMARY KEY,
                             job_group INT NOT NULL,
                             job_id INT NOT NULL,
                             executor_address VARCHAR(255),
                             executor_handler VARCHAR(255),
                             executor_param TEXT,
                             executor_sharding_param VARCHAR(20),
                             executor_fail_retry_count INT NOT NULL DEFAULT 0,
                             trigger_time TIMESTAMP,
                             trigger_code INT NOT NULL,
                             trigger_msg TEXT,
                             handle_time TIMESTAMP,
                             handle_code INT NOT NULL,
                             handle_msg TEXT,
                             alarm_status INT2 NOT NULL DEFAULT 0
);

-- 日志报表
CREATE TABLE xxl_job_log_report (
                                    id SERIAL PRIMARY KEY,
                                    trigger_day TIMESTAMP NOT NULL,
                                    running_count INT NOT NULL DEFAULT 0,
                                    suc_count INT NOT NULL DEFAULT 0,
                                    fail_count INT NOT NULL DEFAULT 0,
                                    update_time TIMESTAMP NOT NULL
);

-- GLUE 日志
CREATE TABLE xxl_job_log_glue (
                                  id SERIAL PRIMARY KEY,
                                  job_id INT NOT NULL,
                                  glue_source TEXT,
                                  glue_remark VARCHAR(128) NOT NULL,
                                  add_time TIMESTAMP,
                                  update_time TIMESTAMP
);

-- 用户
CREATE TABLE xxl_job_user (
                              id SERIAL PRIMARY KEY,
                              username VARCHAR(50) NOT NULL,
                              password VARCHAR(50) NOT NULL,
                              role INT2 NOT NULL,
                              permission VARCHAR(255)
);

-- 锁
CREATE TABLE xxl_job_lock (
                              lock_name VARCHAR(50) PRIMARY KEY
);

-- 初始化数据
INSERT INTO xxl_job_user (username, password, role, permission) VALUES ('admin', 'e10adc3949ba59abbe56e057f20f883e', 1, NULL);
INSERT INTO xxl_job_lock (lock_name) VALUES ('schedule_lock');