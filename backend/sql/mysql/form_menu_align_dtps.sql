-- ============================================================================
-- 表单设计器菜单 —— 完全对齐 dtps 的菜单配置与动态路由设计
--
-- 背景：
--   dtps 数据库（dtps.system_menu）里表单设计器模块只有 2 个可见子菜单：
--     - 模板列表   (path=index, component=form-designer/index, component_name=FormDesignerTemplateList)
--     - 场景业务字典 (path=dict,  component=form-designer/dict/index, component_name=FormDesignerDict)
--   权限标识：主菜单为空；按钮只有 form:data:create / form:dict:create/delete/update。
--   dtps 后端不校验 @PreAuthorize（模板级权限走业务矩阵），前端 v-hasPermi 仅用上述 5 个标识。
--
--   当前项目原配置是「表单模板/表单数据/表单字典/业务填写」4 个菜单 + 13 个菜单级权限，
--   命名、排序、图标、component_name 全部与 dtps 不一致，且 component_name=FormDesigner/FormDict
--   与组件 defineOptions.name=FormDesignerTemplateList/FormDesignerDict 不匹配（keep-alive 失效）。
--
-- 本脚本：
--   1. 逻辑删除 90000 段旧菜单（表单模板/表单数据/表单字典/业务填写及所有按钮权限）。
--   2. 按 dtps 结构重建，ID 仍用 90000 段（项目内部一致性），展示属性 100% 对齐 dtps：
--      - 名称：表单设计器 / 模板列表 / 场景业务字典
--      - 排序：3 / 10 / 101 / 11 / 110 / 111 / 112
--      - 图标：ep:document / ep:edit-pen / fa:align-justify
--      - component / component_name 与 dtps 完全一致
--      - 权限标识与 dtps 完全一致（主菜单空，按钮 5 个）
--   3. 配套后端已移除 form 模块 @PreAuthorize，对齐 dtps「不靠菜单权限校验」的设计。
--
-- 注意：Docker initdb 连接默认 latin1，必须显式 SET NAMES utf8mb4，否则中文菜单名二次编码乱码。
-- 幂等：可重复执行（先删后插）。
-- ============================================================================

SET NAMES utf8mb4;

-- 1. 清理 90000 段旧菜单（含角色关联）
DELETE FROM system_role_menu WHERE menu_id BETWEEN 90000 AND 90099;
DELETE FROM system_menu WHERE id BETWEEN 90000 AND 90099;

-- 2. 顶级目录：表单设计器（= dtps 12732）
--    dtps: type=1, sort=3, parent=0, path=/form-designer, icon=ep:document, component=NULL
INSERT INTO `system_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
   `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
  (90000, '表单设计器', '', 1, 3, 0, '/form-designer', 'ep:document', NULL, NULL,
   0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 3. 子菜单：模板列表（= dtps 12733）
--    dtps: type=2, sort=10, parent=12732, path=index, icon=ep:edit-pen,
--          component=form-designer/index, component_name=FormDesignerTemplateList, permission=''
INSERT INTO `system_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
   `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
  (90001, '模板列表', '', 2, 10, 90000, 'index', 'ep:edit-pen', 'form-designer/index', 'FormDesignerTemplateList',
   0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 4. 按钮：表单数据新增（= dtps 12738，挂在模板列表下）
--    dtps: type=3, sort=101, parent=12733, permission=form:data:create
INSERT INTO `system_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
   `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
  (90011, '表单数据新增', 'form:data:create', 3, 101, 90001, '', '', NULL, NULL,
   0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 5. 子菜单：场景业务字典（= dtps 12734）
--    dtps: type=2, sort=11, parent=12732, path=dict, icon=fa:align-justify,
--          component=form-designer/dict/index, component_name=FormDesignerDict, permission=''
INSERT INTO `system_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
   `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
  (90003, '场景业务字典', '', 2, 11, 90000, 'dict', 'fa:align-justify', 'form-designer/dict/index', 'FormDesignerDict',
   0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 6. 按钮：字典新增/删除/编辑（= dtps 12735/12736/12737，挂在场景业务字典下）
--    dtps: sort=110/111/112, permission=form:dict:create/delete/update
INSERT INTO `system_menu`
  (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`,
   `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
  (90031, '新增字典', 'form:dict:create', 3, 110, 90003, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0'),
  (90032, '删除字典', 'form:dict:delete', 3, 111, 90003, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0'),
  (90033, '编辑字典', 'form:dict:update', 3, 112, 90003, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 7. 授权给超级管理员以外的角色时按需执行（当前项目表单菜单无角色授权，超管走全部权限）：
-- INSERT INTO system_role_menu (role_id, menu_id) VALUES (163, 90000), (163, 90001), ...;
-- 注意：若沿用 dtps 的「场景库管理员」(code=cjk_admin) 授权模型，需先在当前库创建该角色。
