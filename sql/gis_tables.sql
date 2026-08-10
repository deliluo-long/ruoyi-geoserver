-- GIS管理模块数据库脚本
-- 执行前请确保已创建 ry-vue 数据库

-- ----------------------------
-- 1. GIS工作空间配置表
-- ----------------------------
DROP TABLE IF EXISTS gis_workspace;
CREATE TABLE gis_workspace (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '工作空间名称',
    uri VARCHAR(255) COMMENT '命名空间URI',
    description VARCHAR(500) COMMENT '描述',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME COMMENT '更新时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS工作空间配置表';

-- ----------------------------
-- 2. GIS数据存储配置表
-- ----------------------------
DROP TABLE IF EXISTS gis_store;
CREATE TABLE gis_store (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    workspace_id BIGINT COMMENT '工作空间ID',
    workspace_name VARCHAR(100) COMMENT '工作空间名称',
    name VARCHAR(100) NOT NULL COMMENT '存储名称',
    type VARCHAR(50) NOT NULL COMMENT '存储类型(VECTOR/RASTER)',
    connection_params TEXT COMMENT '连接参数JSON',
    description VARCHAR(500) COMMENT '描述',
    enabled TINYINT DEFAULT 1 COMMENT '是否启用',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志'
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS数据存储配置表';

-- ----------------------------
-- 3. GIS图层配置表
-- ----------------------------
DROP TABLE IF EXISTS gis_layer;
CREATE TABLE gis_layer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    workspace_id BIGINT COMMENT '工作空间ID',
    workspace_name VARCHAR(100) COMMENT '工作空间名称',
    store_id BIGINT COMMENT '数据存储ID',
    store_name VARCHAR(100) COMMENT '数据存储名称',
    name VARCHAR(100) NOT NULL COMMENT '图层名称',
    title VARCHAR(200) COMMENT '图层标题',
    type VARCHAR(20) COMMENT '图层类型(VECTOR/RASTER)',
    srs VARCHAR(50) COMMENT '坐标参考系统',
    style_name VARCHAR(100) COMMENT '样式名称',
    min_x DOUBLE COMMENT '最小X坐标',
    max_x DOUBLE COMMENT '最大X坐标',
    min_y DOUBLE COMMENT '最小Y坐标',
    max_y DOUBLE COMMENT '最大Y坐标',
    description VARCHAR(500) COMMENT '描述',
    enabled TINYINT DEFAULT 1 COMMENT '是否启用',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志'
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS图层配置表';

-- ----------------------------
-- 4. GIS样式配置表
-- ----------------------------
DROP TABLE IF EXISTS gis_style;
CREATE TABLE gis_style (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '样式名称',
    workspace_name VARCHAR(100) COMMENT '工作空间名称',
    format VARCHAR(20) DEFAULT 'sld' COMMENT '样式格式(sld/css)',
    sld_content TEXT COMMENT 'SLD样式内容',
    description VARCHAR(500) COMMENT '描述',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志',
    UNIQUE KEY uk_name_workspace (name, workspace_name)
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS样式配置表';

-- ----------------------------
-- 5. GIS地图配置表
-- ----------------------------
DROP TABLE IF EXISTS gis_map;
CREATE TABLE gis_map (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '地图名称',
    title VARCHAR(200) COMMENT '地图标题',
    center_x DOUBLE COMMENT '中心点X坐标',
    center_y DOUBLE COMMENT '中心点Y坐标',
    zoom INT COMMENT '缩放级别',
    min_zoom INT COMMENT '最小缩放级别',
    max_zoom INT COMMENT '最大缩放级别',
    projection VARCHAR(20) DEFAULT 'EPSG:3857' COMMENT '投影坐标系',
    layers TEXT COMMENT '图层配置JSON',
    description VARCHAR(500) COMMENT '描述',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME COMMENT '创建时间',
    del_flag CHAR(1) DEFAULT '0' COMMENT '删除标志'
) ENGINE=InnoDB AUTO_INCREMENT=1 COMMENT='GIS地图配置表';

-- ----------------------------
-- 6. GIS菜单权限数据
-- ----------------------------
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
('GIS管理', 0, 6, 'gis', NULL, NULL, 'M', '0', '0', '', 'map', 'admin', NOW(), '', NULL, 'GIS管理目录');

SET @gis_menu_id = LAST_INSERT_ID();

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
('工作空间', @gis_menu_id, 1, 'workspace', 'gis/workspace/index', NULL, 'C', '0', '0', 'gis:workspace:list', 'tree', 'admin', NOW(), '', NULL, '工作空间菜单'),
('数据存储', @gis_menu_id, 2, 'store', 'gis/store/index', NULL, 'C', '0', '0', 'gis:store:list', 'database', 'admin', NOW(), '', NULL, '数据存储菜单'),
('图层管理', @gis_menu_id, 3, 'layer', 'gis/layer/index', NULL, 'C', '0', '0', 'gis:layer:list', 'layers', 'admin', NOW(), '', NULL, '图层管理菜单'),
('样式管理', @gis_menu_id, 4, 'style', 'gis/style/index', NULL, 'C', '0', '0', 'gis:style:list', 'brush', 'admin', NOW(), '', NULL, '样式管理菜单'),
('地图服务', @gis_menu_id, 5, 'service', 'gis/service/index', NULL, 'C', '0', '0', 'gis:service:list', 'server', 'admin', NOW(), '', NULL, '地图服务菜单'),
('地图浏览', @gis_menu_id, 6, 'viewer', 'gis/viewer/index', NULL, 'C', '0', '0', 'gis:viewer:view', 'map', 'admin', NOW(), '', NULL, '地图浏览菜单');

-- ----------------------------
-- 7. 工作空间按钮权限
-- ----------------------------
SET @workspace_menu_id = (SELECT menu_id FROM sys_menu WHERE perms = 'gis:workspace:list' AND parent_id = @gis_menu_id);
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
('工作空间查询', @workspace_menu_id, 1, '', NULL, NULL, 'F', '0', '0', 'gis:workspace:query', '#', 'admin', NOW(), '', NULL, ''),
('工作空间新增', @workspace_menu_id, 2, '', NULL, NULL, 'F', '0', '0', 'gis:workspace:add', '#', 'admin', NOW(), '', NULL, ''),
('工作空间修改', @workspace_menu_id, 3, '', NULL, NULL, 'F', '0', '0', 'gis:workspace:edit', '#', 'admin', NOW(), '', NULL, ''),
('工作空间删除', @workspace_menu_id, 4, '', NULL, NULL, 'F', '0', '0', 'gis:workspace:remove', '#', 'admin', NOW(), '', NULL, '');

-- ----------------------------
-- 8. 图层按钮权限
-- ----------------------------
SET @layer_menu_id = (SELECT menu_id FROM sys_menu WHERE perms = 'gis:layer:list' AND parent_id = @gis_menu_id);
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
('图层查询', @layer_menu_id, 1, '', NULL, NULL, 'F', '0', '0', 'gis:layer:query', '#', 'admin', NOW(), '', NULL, ''),
('图层新增', @layer_menu_id, 2, '', NULL, NULL, 'F', '0', '0', 'gis:layer:add', '#', 'admin', NOW(), '', NULL, ''),
('图层修改', @layer_menu_id, 3, '', NULL, NULL, 'F', '0', '0', 'gis:layer:edit', '#', 'admin', NOW(), '', NULL, ''),
('图层删除', @layer_menu_id, 4, '', NULL, NULL, 'F', '0', '0', 'gis:layer:remove', '#', 'admin', NOW(), '', NULL, '');

-- ----------------------------
-- 9. 样式按钮权限
-- ----------------------------
SET @style_menu_id = (SELECT menu_id FROM sys_menu WHERE perms = 'gis:style:list' AND parent_id = @gis_menu_id);
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
('样式查询', @style_menu_id, 1, '', NULL, NULL, 'F', '0', '0', 'gis:style:query', '#', 'admin', NOW(), '', NULL, ''),
('样式新增', @style_menu_id, 2, '', NULL, NULL, 'F', '0', '0', 'gis:style:add', '#', 'admin', NOW(), '', NULL, ''),
('样式修改', @style_menu_id, 3, '', NULL, NULL, 'F', '0', '0', 'gis:style:edit', '#', 'admin', NOW(), '', NULL, ''),
('样式删除', @style_menu_id, 4, '', NULL, NULL, 'F', '0', '0', 'gis:style:remove', '#', 'admin', NOW(), '', NULL, '');

-- ----------------------------
-- 10. 数据存储按钮权限
-- ----------------------------
SET @store_menu_id = (SELECT menu_id FROM sys_menu WHERE perms = 'gis:store:list' AND parent_id = @gis_menu_id);
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, query, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
('存储查询', @store_menu_id, 1, '', NULL, NULL, 'F', '0', '0', 'gis:store:query', '#', 'admin', NOW(), '', NULL, ''),
('存储新增', @store_menu_id, 2, '', NULL, NULL, 'F', '0', '0', 'gis:store:add', '#', 'admin', NOW(), '', NULL, ''),
('存储修改', @store_menu_id, 3, '', NULL, NULL, 'F', '0', '0', 'gis:store:edit', '#', 'admin', NOW(), '', NULL, ''),
('存储删除', @store_menu_id, 4, '', NULL, NULL, 'F', '0', '0', 'gis:store:remove', '#', 'admin', NOW(), '', NULL, '');
