-- 1. 删除"系统监控"及其子菜单
DELETE FROM sys_role_menu WHERE menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 2 OR parent_id = 2) t);
DELETE FROM sys_menu WHERE menu_id = 2 OR parent_id = 2;

-- 2. 删除"系统工具"及其子菜单
DELETE FROM sys_role_menu WHERE menu_id IN (SELECT menu_id FROM (SELECT menu_id FROM sys_menu WHERE menu_id = 3 OR parent_id = 3) t);
DELETE FROM sys_menu WHERE menu_id = 3 OR parent_id = 3;

-- 3. 删除"若依官网"
DELETE FROM sys_role_menu WHERE menu_id = 4;
DELETE FROM sys_menu WHERE menu_id = 4;

-- 4. 调整顺序：GIS管理排第1，系统管理排第2
UPDATE sys_menu SET order_num = 1 WHERE menu_id = 2000;
UPDATE sys_menu SET order_num = 2 WHERE menu_id = 1;

-- 5. 验证结果
SELECT menu_id, menu_name, parent_id, order_num, path, menu_type FROM sys_menu WHERE parent_id = 0 ORDER BY order_num;
