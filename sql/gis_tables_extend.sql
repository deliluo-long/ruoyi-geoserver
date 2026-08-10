-- GIS管理模块补充菜单权限

-- 获取GIS管理菜单ID
SET @gis_menu_id = 2000;

-- 添加图层组菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
('图层组', @gis_menu_id, 4, 'layergroup', 'gis/layergroup/index', 'C', '0', '0', 'gis:layergroup:list', 'tree-table', 'admin', NOW());

-- 添加空间分析菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
('空间分析', @gis_menu_id, 7, 'analysis', 'gis/analysis/index', 'C', '0', '0', 'gis:analysis:list', 'chart', 'admin', NOW());

-- 添加空间分析任务表
DROP TABLE IF EXISTS gis_analysis_task;
CREATE TABLE gis_analysis_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '任务名称',
    type VARCHAR(50) NOT NULL COMMENT '分析类型',
    input_layer VARCHAR(200) COMMENT '输入图层',
    output_layer VARCHAR(200) COMMENT '输出图层',
    analysis_params TEXT COMMENT '参数配置JSON',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态',
    result TEXT COMMENT '执行结果',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    end_time DATETIME COMMENT '结束时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志'
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS空间分析任务表';

-- 添加图层组配置表
DROP TABLE IF EXISTS gis_layer_group;
CREATE TABLE gis_layer_group (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    workspace_id BIGINT COMMENT '工作空间ID',
    name VARCHAR(100) NOT NULL COMMENT '图层组名称',
    title VARCHAR(200) COMMENT '图层组标题',
    mode VARCHAR(20) COMMENT '模式',
    bounds VARCHAR(200) COMMENT '边界范围',
    layers TEXT COMMENT '包含图层JSON',
    description VARCHAR(500) COMMENT '描述',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志'
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS图层组配置表';
