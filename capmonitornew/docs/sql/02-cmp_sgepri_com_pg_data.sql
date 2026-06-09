
-- ----------------------------
-- 11、字典类型表数据
-- ----------------------------
INSERT INTO sys_dict_type VALUES(1,  '用户性别', 'sys_user_sex',        '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '用户性别列表');
INSERT INTO sys_dict_type VALUES(2,  '菜单状态', 'sys_show_hide',       '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '菜单状态列表');
INSERT INTO sys_dict_type VALUES(3,  '系统开关', 'sys_normal_disable',  '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '系统开关列表');
INSERT INTO sys_dict_type VALUES(4,  '任务状态', 'sys_job_status',      '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '任务状态列表');
INSERT INTO sys_dict_type VALUES(5,  '任务分组', 'sys_job_group',       '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '任务分组列表');
INSERT INTO sys_dict_type VALUES(6,  '系统是否', 'sys_yes_no',          '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '系统是否列表');
INSERT INTO sys_dict_type VALUES(7,  '通知类型', 'sys_notice_type',     '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '通知类型列表');
INSERT INTO sys_dict_type VALUES(8,  '通知状态', 'sys_notice_status',   '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '通知状态列表');
INSERT INTO sys_dict_type VALUES(9,  '操作类型', 'sys_oper_type',       '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '操作类型列表');
INSERT INTO sys_dict_type VALUES(10, '系统状态', 'sys_common_status',   '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '登录状态列表');

-- ----------------------------
-- 12、字典数据表数据
-- ----------------------------
INSERT INTO sys_dict_data VALUES(1,  1,  '男',       '0',       'sys_user_sex',        '',   '',        'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '性别男');
INSERT INTO sys_dict_data VALUES(2,  2,  '女',       '1',       'sys_user_sex',        '',   '',        'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '性别女');
INSERT INTO sys_dict_data VALUES(3,  3,  '未知',     '2',       'sys_user_sex',        '',   '',        'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '性别未知');
INSERT INTO sys_dict_data VALUES(4,  1,  '显示',     '0',       'sys_show_hide',       '',   'primary', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '显示菜单');
INSERT INTO sys_dict_data VALUES(5,  2,  '隐藏',     '1',       'sys_show_hide',       '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '隐藏菜单');
INSERT INTO sys_dict_data VALUES(6,  1,  '正常',     '0',       'sys_normal_disable',  '',   'primary', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '正常状态');
INSERT INTO sys_dict_data VALUES(7,  2,  '停用',     '1',       'sys_normal_disable',  '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '停用状态');
INSERT INTO sys_dict_data VALUES(8,  1,  '正常',     '0',       'sys_job_status',      '',   'primary', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '正常状态');
INSERT INTO sys_dict_data VALUES(9,  2,  '暂停',     '1',       'sys_job_status',      '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '停用状态');
INSERT INTO sys_dict_data VALUES(10, 1,  '默认',     'DEFAULT', 'sys_job_group',       '',   '',        'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '默认分组');
INSERT INTO sys_dict_data VALUES(11, 2,  '系统',     'SYSTEM',  'sys_job_group',       '',   '',        'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '系统分组');
INSERT INTO sys_dict_data VALUES(12, 1,  '是',       'Y',       'sys_yes_no',          '',   'primary', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '系统默认是');
INSERT INTO sys_dict_data VALUES(13, 2,  '否',       'N',       'sys_yes_no',          '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '系统默认否');
INSERT INTO sys_dict_data VALUES(14, 1,  '通知',     '1',       'sys_notice_type',     '',   'warning', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '通知');
INSERT INTO sys_dict_data VALUES(15, 2,  '公告',     '2',       'sys_notice_type',     '',   'success', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '公告');
INSERT INTO sys_dict_data VALUES(16, 1,  '正常',     '0',       'sys_notice_status',   '',   'primary', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '正常状态');
INSERT INTO sys_dict_data VALUES(17, 2,  '关闭',     '1',       'sys_notice_status',   '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '关闭状态');
INSERT INTO sys_dict_data VALUES(18, 99, '其他',     '0',       'sys_oper_type',       '',   'info',    'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '其他操作');
INSERT INTO sys_dict_data VALUES(19, 1,  '新增',     '1',       'sys_oper_type',       '',   'info',    'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '新增操作');
INSERT INTO sys_dict_data VALUES(20, 2,  '修改',     '2',       'sys_oper_type',       '',   'info',    'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '修改操作');
INSERT INTO sys_dict_data VALUES(21, 3,  '删除',     '3',       'sys_oper_type',       '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '删除操作');
INSERT INTO sys_dict_data VALUES(22, 4,  '授权',     '4',       'sys_oper_type',       '',   'primary', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '授权操作');
INSERT INTO sys_dict_data VALUES(23, 5,  '导出',     '5',       'sys_oper_type',       '',   'warning', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '导出操作');
INSERT INTO sys_dict_data VALUES(24, 6,  '导入',     '6',       'sys_oper_type',       '',   'warning', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '导入操作');
INSERT INTO sys_dict_data VALUES(25, 7,  '强退',     '7',       'sys_oper_type',       '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '强退操作');
INSERT INTO sys_dict_data VALUES(26, 8,  '生成代码', '8',       'sys_oper_type',       '',   'warning', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '生成操作');
INSERT INTO sys_dict_data VALUES(27, 9,  '清空数据', '9',       'sys_oper_type',       '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '清空操作');
INSERT INTO sys_dict_data VALUES(28, 1,  '成功',     '0',       'sys_common_status',   '',   'primary', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '正常状态');
INSERT INTO sys_dict_data VALUES(29, 2,  '失败',     '1',       'sys_common_status',   '',   'danger',  'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '停用状态');


-- =============================
-- 访问权限字典类型和数据
-- =============================

-- 字典类型
INSERT INTO sys_dict_type VALUES(11, '访问权限', 'cap_access_permission', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '访问权限列表');

-- 字典数据
INSERT INTO sys_dict_data VALUES(30, 1, '私有', 'private', 'cap_access_permission', '', 'danger', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '私有权限');
INSERT INTO sys_dict_data VALUES(31, 2, '公开', 'public', 'cap_access_permission', '', 'primary', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '公开权限');

-- 字典类型数据
INSERT INTO sys_dict_type (dict_name,dict_type,status,create_by,created_at,update_by,updated_at,remark) VALUES
	 ('设备类型','cap_device_model','0','admin', CURRENT_TIMESTAMP,'',NULL,'设备类型'),
	 ('任务阶段状态','cap_task_stage_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'任务状态'),
	 ('模型类型','cap_model_type','0','admin', CURRENT_TIMESTAMP,'',NULL,'模型类型'),
	 ('设备文件类型','cap_device_file_type','0','admin', CURRENT_TIMESTAMP,'',NULL,'设备文件类型，包括驱动，固件，其他资源文件'),
	 ('文件状态','cap_file_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'文件状态'),
	 ('上传状态','cap_upload_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'文件上传状态'),
	 ('资源状态','cap_resource_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'资源状态（模型、镜像等通用）'),
	 ('分片状态','cap_chunk_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'分片上传状态'),
	 ('文件角色','cap_file_role','0','admin', CURRENT_TIMESTAMP,'',NULL,'文件角色类型'),
     ('硬件类型','cap_hardware_type','0','admin', CURRENT_TIMESTAMP,'',NULL,'硬件类型'),
     ('架构','cap_architecture','0','admin', CURRENT_TIMESTAMP,'',NULL,'架构类型'),
     ('套件来源','cap_suite_source','0','admin', CURRENT_TIMESTAMP,'',NULL,'套件来源'),
     ('算力卡厂商','cap_accelerator_manufacturer','0','admin', CURRENT_TIMESTAMP,'',NULL,'算力卡厂商');

-- ==================== cap_task_stage_status ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '待处理', 'pending', 'cap_task_stage_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '待处理'),
(2, '运行中', 'running', 'cap_task_stage_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '运行中'),
(3, '任务成功', 'success', 'cap_task_stage_status', '', '', 'Y', '0', 'admin', CURRENT_TIMESTAMP, 'admin', '2025-09-01 19:48:50', '任务成功'),
(4, '任务失败', 'error', 'cap_task_stage_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '任务失败'),
(5, '停止任务', 'stopped', 'cap_task_stage_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '停止任务');

-- ==================== cap_device_file_type ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '驱动', 'driver', 'cap_device_file_type', '', '', 'Y', '0', 'admin', CURRENT_TIMESTAMP, 'admin', '2025-09-01 20:22:33', '驱动文件'),
(2, '固件', 'firmware', 'cap_device_file_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '固件文件'),
(3, '其他文件', 'other', 'cap_device_file_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '其他文件');

-- ==================== cap_file_status （只有device_file使用，后续和设备文件模块一起删除）====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '下载中', 'downloading', 'cap_file_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '下载中'),
(2, '上传中', 'uploading', 'cap_file_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '上传中'),
(3, '就绪', 'ready', 'cap_file_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '就绪'),
(4, '错误', 'error', 'cap_file_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '错误');

-- ==================== cap_upload_status ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '初始化', 'init', 'cap_upload_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '初始化'),
(2, '上传中', 'uploading', 'cap_upload_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '上传中'),
(3, '暂停', 'paused', 'cap_upload_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '已暂停'),
(4, '成功', 'success', 'cap_upload_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '上传成功'),
(5, '失败', 'failed', 'cap_upload_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '上传失败');

-- ==================== cap_resource_status ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '草稿', 'draft', 'cap_resource_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '只有元数据，未上传文件'),
(2, '上传中', 'uploading', 'cap_resource_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '文件上传中'),
(3, '推送中', 'pushing', 'cap_resource_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '文件已上传MinIO，正在推送到Harbor'),
(4, '可用', 'ready', 'cap_resource_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '文件上传成功，资源可用'),
(5, '失败', 'failed', 'cap_resource_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '文件上传失败');

-- ==================== cap_chunk_status ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '待处理', 'pending', 'cap_chunk_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '待上传'),
(2, '成功', 'success', 'cap_chunk_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '上传成功'),
(3, '失败', 'failed', 'cap_chunk_status', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '上传失败');

-- ==================== cap_file_role ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, 'main', 'main', 'cap_file_role', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '主文件'),
(2, 'weight', 'weight', 'cap_file_role', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '权重文件'),
(3, 'config', 'config', 'cap_file_role', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '配置文件'),
(4, 'tokenizer', 'tokenizer', 'cap_file_role', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '词表文件'),
(5, 'other', 'other', 'cap_file_role', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '其他文件');

-- ==================== cap_device_model ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, 'GeForce RTX 4090', 'rtx_4090', 'cap_device_model', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'nvidia 4090'),
(2, '华为 910B', 'huawei_910b', 'cap_device_model', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '华为 910B'),
(3, 'RTX 5060Ti', 'rtx_5060ti', 'cap_device_model', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'RTX 5060Ti');

-- ==================== cap_model_type ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '大语言模型', 'llm', 'cap_model_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '大语言模型'),
(2, '多模态', 'multimodal', 'cap_model_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '多模态'),
(3, '计算机视觉', 'cv', 'cap_model_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '计算机视觉'),
(4, '向量模型', 'embedding', 'cap_model_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '向量模型'),
(5, '语音模型', 'speech', 'cap_model_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '语音模型'),
(6, '其他', 'other', 'cap_model_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '其他');

-- ==================== cap_hardware_type ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, 'NVIDIA', 'nvidia', 'cap_hardware_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'NVIDIA GPU'),
(2, 'APG', 'apg', 'cap_hardware_type', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'APG芯片'),
(3, '昆仑芯', 'kunlunxin', 'cap_hardware_type', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '昆仑芯'),
(4, '海光DCU', 'hygon_dcu', 'cap_hardware_type', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '海光DCU'),
(5, '华为Ascend', 'huawei_ascend', 'cap_hardware_type', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '华为昇腾'),
(6, 'CPU', 'cpu', 'cap_hardware_type', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '通用CPU');

-- ==================== cap_architecture ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, 'x86', 'x86', 'cap_architecture', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'x86架构'),
(2, 'ARM', 'arm', 'cap_architecture', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'ARM架构');

-- ==================== cap_suite_source ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '平台内置', 'platform', 'cap_suite_source', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '平台内置套件'),
(2, '用户自定义', 'custom', 'cap_suite_source', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '用户自定义套件');

-- ==================== cap_accelerator_manufacturer 算力卡厂商 ====================
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '英伟达', 'nvidia', 'cap_accelerator_manufacturer', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, 'NVIDIA'),
(2, '昇腾', 'ascend', 'cap_accelerator_manufacturer', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '华为昇腾'),
(3, '昆仑芯', 'kunlunxin', 'cap_accelerator_manufacturer', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '百度昆仑芯'),
(4, '寒武纪', 'cambricon', 'cap_accelerator_manufacturer', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '寒武纪');

-- ==================== cap_quantization_version 模型量化版本 ====================
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, created_at, update_by, updated_at, remark) VALUES
('模型量化版本', 'cap_quantization_version', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '模型量化版本：2bit, 3bit, 4bit, 5bit, 6bit, 8bit, 16bit, 32bit');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '2bit', '2bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '2位量化'),
(2, '3bit', '3bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '3位量化'),
(3, '4bit', '4bit', 'cap_quantization_version', NULL, NULL, 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '4位量化'),
(4, '5bit', '5bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '5位量化'),
(5, '6bit', '6bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '6位量化'),
(6, '8bit', '8bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '8位量化'),
(7, '16bit', '16bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '16位量化'),
(8, '32bit', '32bit', 'cap_quantization_version', NULL, NULL, 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '32位量化（全精度）');

-- ==================== cap_alloc_status 资源池分配状态 ====================
INSERT INTO sys_dict_type (dict_name,dict_type,status,create_by,created_at,update_by,updated_at,remark) VALUES
	 ('资源池分配状态','cap_alloc_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'资源池分配状态：待分配、已分配');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '待分配', 'unallocated', 'cap_alloc_status', '', 'info', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '资源池待分配'),
(2, '已分配', 'allocated', 'cap_alloc_status', '', 'success', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '资源池已分配');

-- ==================== cap_node_status 节点状态 ====================
INSERT INTO sys_dict_type (dict_name,dict_type,status,create_by,created_at,update_by,updated_at,remark) VALUES
	 ('节点状态','cap_node_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'节点状态：正常、离线');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '正常', 'ready', 'cap_node_status', '', 'success', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '节点正常运行'),
(2, '离线', 'notready', 'cap_node_status', '', 'danger', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '节点离线');

-- ----------------------------
-- 集群类型字典
-- ----------------------------
INSERT INTO sys_dict_type (dict_name,dict_type,status,create_by,created_at,update_by,updated_at,remark) VALUES
('集群类型', 'cap_cluster_type', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '集群类型列表');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1,  '云侧', 'cloud',    'cap_cluster_type', '', 'primary', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '云侧'),
(2,  '边侧',    'edge',   'cap_cluster_type', '', 'info', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '边侧'),
(3,  '端侧',    'end',   'cap_cluster_type', '', 'success', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '端侧');

-- ==================== cap_accelerator_type 算力卡类型数据 ====================
INSERT INTO cap_accelerator_type (accelerator_code, accelerator_name, accelerator_model, manufacturer, architecture, status, memory_size, memory_type, memory_bandwidth, tflops_fp64, tflops_fp32, tflops_fp16, tflops_bf16, tops_int8, core_count, tensor_cores, interface_type, pcie_version, interconnect_bandwidth, max_power, description, resource_name, created_at, updated_at, is_deleted)
VALUES
('NVIDIA-RTX4090-24GB', 'RTX 4090 24GB', 'RTX4090', '英伟达', 'Ada Lovelace', 1, 24, 'GDDR6X', 1008.0, 0.082, 82.6, 330.2, NULL, NULL, 16384, 512, 'PCIe', 'Gen4', NULL, 450, 'NVIDIA旗舰消费级显卡，24GB GDDR6X显存，适用于AI推理和轻量训练', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-RTX5080-16GB', 'RTX 5080 16GB', 'RTX5080', '英伟达', 'Blackwell', 1, 16, 'GDDR7', 1024.0, NULL, NULL, NULL, NULL, NULL, 10752, 336, 'PCIe', 'Gen5', NULL, 360, 'NVIDIA新一代高端消费级显卡，16GB GDDR7显存', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-RTX5090-32GB', 'RTX 5090 32GB', 'RTX5090', '英伟达', 'Blackwell', 1, 32, 'GDDR7', 1792.0, NULL, NULL, NULL, NULL, NULL, 21760, 680, 'PCIe', 'Gen5', NULL, 575, 'NVIDIA新一代旗舰消费级显卡，32GB GDDR7显存，顶级性能', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-A100-SXM-40GB', 'A100 40GB SXM', 'A100', '英伟达', 'Ampere', 1, 40, 'HBM2', 1555.0, 9.7, 312.0, 624.0, NULL, NULL, 6912, 432, 'SXM', 'Gen4', 600.0, 400, 'NVIDIA数据中心级AI训练推理显卡，40GB HBM2显存，SXM接口', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-A100-SXM-80GB', 'A100 80GB SXM', 'A100', '英伟达', 'Ampere', 1, 80, 'HBM2e', 2039.0, 9.7, 312.0, 624.0, NULL, NULL, 6912, 432, 'SXM', 'Gen4', 600.0, 400, 'NVIDIA数据中心级AI训练推理显卡，80GB HBM2e显存，SXM接口', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-H100-SXM-80GB', 'H100 80GB SXM', 'H100', '英伟达', 'Hopper', 1, 80, 'HBM3', 3350.0, 34.0, 67.0, 1979.0, 1979.0, 3958.0, 16896, 528, 'SXM', 'Gen5', 900.0, 700, 'NVIDIA新一代数据中心级AI训练推理显卡，80GB HBM3显存，Transformer加速引擎', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-H200-SXM-141GB', 'H200 141GB SXM', 'H200', '英伟达', 'Hopper', 1, 141, 'HBM3e', 4800.0, 34.0, 67.0, 1979.0, 1979.0, 3958.0, 16896, 528, 'SXM', 'Gen5', 900.0, 700, 'NVIDIA大显存数据中心级AI训练推理显卡，141GB HBM3e显存，适合超大模型', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('Huawei-Ascend910B-32GB', '昇腾 910B 32GB', '910B', '昇腾', 'DaVinci', 1, 32, 'HBM', 1200.0, 37.6, 75.2, 300.8, NULL, 601.6, 512, 256, 'OAM', 'Gen4', 392.0, 310, '华为昇腾AI处理器，32GB HBM显存，适用于AI训练和推理', 'huawei.com/Ascend910', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('Huawei-Ascend910C-64GB', '昇腾 910C 64GB', '910C', '昇腾', 'DaVinci', 1, 64, 'HBM2e', 2400.0, 75.2, 150.4, 601.6, NULL, 1203.2, 1024, 512, 'OAM', 'Gen4', 784.0, 350, '华为新一代昇腾AI处理器，64GB HBM2e显存，算力大幅提升', 'huawei.com/Ascend910', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('Baidu-Kunlun-P800-64GB', '昆仑芯 P800 64GB', 'P800', '昆仑芯', 'XPU-P', 1, 64, 'HBM', NULL, NULL, NULL, 345.0, 345.0, 256.0, NULL, NULL, 'PCIe', 'Gen4', NULL, 150, '百度自研AI加速卡，64GB HBM显存，XPU-P架构，支持大模型训练和推理，显存规格优于同类GPU 20%-50%，单机8卡可运行671B参数模型', 'baidu.com/xpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('Cambricon-MLU370-X8-48GB', 'MLU370-X8 48GB', 'MLU370', '寒武纪', 'MLUarch03', 1, 48, 'HBM2', 614.4, NULL, NULL, 96.0, NULL, 256.0, NULL, NULL, 'PCIe', 'Gen4', NULL, 150, '寒武纪思元370系列AI加速卡，48GB HBM2显存，双芯设计，支持FP16/INT8混合精度，广泛应用于大模型推理和训练', 'cambricon.com/mlu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0),
('NVIDIA-BG10-96GB', 'BG10 96GB', 'BG10', '英伟达', '', 1, 96, 'HBM2', 614.4, NULL, NULL, 96.0, NULL, 256.0, NULL, NULL, 'PCIe', 'Gen4', NULL, 150, 'nvidia bg10 96G', 'nvidia.com/gpu', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);

-- ==================== cap_machine_pool_status 机器池状态 ====================
INSERT INTO sys_dict_type (dict_name,dict_type,status,create_by,created_at,update_by,updated_at,remark) VALUES
	 ('机器池状态','cap_machine_pool_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'机器池状态：上线、下线');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '下线', 'offline', 'cap_machine_pool_status', '', 'danger', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '机器池下线'),
(2, '上线', 'online', 'cap_machine_pool_status', '', 'success', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '机器池上线');

-- ==================== cap_cluster_status 集群状态 ====================
INSERT INTO sys_dict_type (dict_name,dict_type,status,create_by,created_at,update_by,updated_at,remark) VALUES
	 ('集群状态','cap_cluster_status','0','admin', CURRENT_TIMESTAMP,'',NULL,'集群状态：正常、停用');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, update_by, updated_at, remark)
VALUES
(1, '正常', 'active', 'cap_cluster_status', '', 'success', 'Y', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '集群正常运行'),
(2, '停用', 'inactive', 'cap_cluster_status', '', 'danger', 'N', '0', 'admin', CURRENT_TIMESTAMP, '', NULL, '集群已停用');

-- ==================== 套件镜像启动配置项预置数据 ====================
INSERT INTO cap_container_param_meta
(param_key, param_label, param_group, input_type, placeholder, default_value, validation_regex, sort_num, remark)
VALUES
-- ---------------- 基础配置 ----------------
('env', '环境变量', '基础配置', 'text', '格式: KEY=VALUE (例如: MODEL_PATH=/app)', NULL, '^.+=.+$', 1, '设置容器内的环境变量'),
('volume', '目录挂载', '基础配置', 'text', '格式: 宿主机路径:容器路径 (例如: /data:/app)', NULL, '^/.+:/.+', 2, '将宿主机目录挂载到容器内'),
('port', '端口映射', '基础配置', 'text', '格式: 容器端口 (例如: 8080)', NULL, '^\\d+$', 3, '容器需要暴露的服务端口'),
('workdir', '工作目录', '基础配置', 'text', '格式: 绝对路径 (例如: /workspace)', NULL, '^/.*', 4, '容器启动后的默认工作目录'),

-- ---------------- 资源限制 ----------------
('memory_limit', '内存限制', '资源限制', 'text', '例如: 64Gi, 128Gi', NULL, '^\\d+(Gi|Mi)$', 10, '容器最大可用内存'),
('cpu_limit', 'CPU限制', '资源限制', 'text', '例如: 4, 8 (单位:核)', NULL, '^\\d+$', 11, '容器最大可用CPU核数'),

-- ---------------- 安全与权限 ----------------
('privileged', '特权模式', '安全配置', 'switch', '开启后将拥有宿主机Root权限', 'false', '^(true|false)$', 20, '是否以特权模式运行容器，慎用'),
('run_as_user', '运行用户ID', '安全配置', 'text', '例如: 1000', NULL, '^\\d+$', 22, '以指定用户ID运行容器进程'),

-- ---------------- 网络与存储高级 ----------------
('host_network', '主机网络', '网络配置', 'switch', '使用宿主机网络命名空间', 'false', '^(true|false)$', 30, '对应 K8s hostNetwork: true');


-- ----------------------------
-- 部署状态字典数据
-- ----------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, created_at, remark)
SELECT '部署状态', 'cap_deploy_status', '0', 'admin', CURRENT_TIMESTAMP, '服务部署状态：待部署、启动中、运行中、部署失败、已停止、已取消'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'cap_deploy_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, remark) VALUES
(1, '待部署', 'pending', 'cap_deploy_status', '', 'info', 'N', '0', 'admin', CURRENT_TIMESTAMP, '部署已创建，等待执行'),
(2, '启动中', 'starting', 'cap_deploy_status', '', 'warning', 'N', '0', 'admin', CURRENT_TIMESTAMP, '部署正在启动'),
(3, '运行中', 'running', 'cap_deploy_status', '', 'success', 'N', '0', 'admin', CURRENT_TIMESTAMP, '部署运行正常'),
(4, '部署失败', 'failed', 'cap_deploy_status', '', 'danger', 'N', '0', 'admin', CURRENT_TIMESTAMP, '部署执行失败'),
(5, '已停止', 'stopped', 'cap_deploy_status', '', 'info', 'N', '0', 'admin', CURRENT_TIMESTAMP, '部署已停止');

-- ----------------------------
-- 调度策略字典数据
-- ----------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, created_at, remark)
SELECT '调度策略', 'cap_scheduling_strategy', '0', 'admin', CURRENT_TIMESTAMP, '部署调度策略'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'cap_scheduling_strategy');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, created_at, remark) VALUES
(1, '默认调度', 'default', 'cap_scheduling_strategy', '', '', 'Y', '0', 'admin', CURRENT_TIMESTAMP, 'K8s默认调度策略'),
(2, '分散调度（软性）', 'spread_soft', 'cap_scheduling_strategy', '', '', 'N', '0', 'admin', CURRENT_TIMESTAMP, '尽量将Pod分散到不同节点（软约束）'),
(3, '分散调度（硬性）', 'spread_hard', 'cap_scheduling_strategy', '', '', 'N', '0', 'admin', CURRENT_TIMESTAMP, '强制将Pod分散到不同节点（硬约束）');