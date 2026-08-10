-- 更新GIS菜单图标（修复缺失的图标引用）
-- 图标对应关系：map(地图/GIS管理) tree(工作空间) database(数据存储) layers(图层管理) brush(样式管理) server(地图服务) map(地图浏览) tree-table(图层组) chart(空间分析)

-- GIS管理目录
UPDATE sys_menu SET icon = 'map' WHERE menu_name = 'GIS管理' AND menu_type = 'M';
-- 工作空间
UPDATE sys_menu SET icon = 'tree' WHERE menu_name = '工作空间' AND menu_type = 'C' AND perms = 'gis:workspace:list';
-- 数据存储
UPDATE sys_menu SET icon = 'database' WHERE menu_name = '数据存储' AND menu_type = 'C' AND perms = 'gis:store:list';
-- 图层管理
UPDATE sys_menu SET icon = 'layers' WHERE menu_name = '图层管理' AND menu_type = 'C' AND perms = 'gis:layer:list';
-- 样式管理
UPDATE sys_menu SET icon = 'brush' WHERE menu_name = '样式管理' AND menu_type = 'C' AND perms = 'gis:style:list';
-- 图层组
UPDATE sys_menu SET icon = 'tree-table' WHERE menu_name = '图层组' AND menu_type = 'C' AND perms = 'gis:layergroup:list';
-- 地图服务
UPDATE sys_menu SET icon = 'server' WHERE menu_name = '地图服务' AND menu_type = 'C' AND perms = 'gis:service:list';
-- 地图浏览
UPDATE sys_menu SET icon = 'map' WHERE menu_name = '地图浏览' AND menu_type = 'C' AND perms = 'gis:viewer:view';
-- 空间分析
UPDATE sys_menu SET icon = 'chart' WHERE menu_name = '空间分析' AND menu_type = 'C' AND perms = 'gis:analysis:list';
