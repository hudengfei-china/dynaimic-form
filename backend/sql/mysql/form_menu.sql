-- ============================================================================
-- 动态表单 —— 菜单与权限初始化（完全对齐 dtps）
--
-- 表单设计器模块菜单结构、排序、图标、组件路径、component_name、权限标识
-- 100% 对齐 dtps 数据库 dtps.system_menu 中 id=12732~12738 的配置。
-- 本项目保留 90000 段 ID（内部标识，避免与上游基线菜单冲突）。
--
-- dtps 对照：
--   12732 表单设计器   type=1 sort=3   parent=0     path=/form-designer  icon=ep:document
--   12733 模板列表     type=2 sort=10  parent=12732 path=index          icon=ep:edit-pen
--                     component=form-designer/index       component_name=FormDesignerTemplateList
--   12738 表单数据新增 type=3 sort=101 parent=12733 permission=form:data:create
--   12734 场景业务字典 type=2 sort=11  parent=12732 path=dict           icon=fa:align-justify
--                     component=form-designer/dict/index  component_name=FormDesignerDict
--   12735 新增字典     type=3 sort=110 parent=12734 permission=form:dict:create
--   12736 删除字典     type=3 sort=111 parent=12734 permission=form:dict:delete
--   12737 编辑字典     type=3 sort=112 parent=12734 permission=form:dict:update
--
-- 重要：Docker initdb 连接默认 latin1，必须显式设 utf8mb4，否则中文菜单名会被二次编码成乱码。
-- 配套：后端 form 模块已移除 @PreAuthorize，对齐 dtps「不靠菜单权限校验」的设计。
-- ============================================================================

SET NAMES utf8mb4;

-- 顶级目录：表单设计器
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES (90000, '表单设计器', '', 1, 3, 0, '/form-designer', 'ep:document', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 子菜单：模板列表
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES (90001, '模板列表', '', 2, 10, 90000, 'index', 'ep:edit-pen', 'form-designer/index', 'FormDesignerTemplateList', 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 按钮：表单数据新增（挂模板列表下）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES (90011, '表单数据新增', 'form:data:create', 3, 101, 90001, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 子菜单：场景业务字典
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES (90003, '场景业务字典', '', 2, 11, 90000, 'dict', 'fa:align-justify', 'form-designer/dict/index', 'FormDesignerDict', 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 按钮：字典新增/删除/编辑（挂场景业务字典下）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES
(90031, '新增字典', 'form:dict:create', 3, 110, 90003, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0'),
(90032, '删除字典', 'form:dict:delete', 3, 111, 90003, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0'),
(90033, '编辑字典', 'form:dict:update', 3, 112, 90003, '', '', NULL, NULL, 0, b'1', b'1', b'1', 'admin', NOW(), 'admin', NOW(), b'0');

-- 如需给指定角色授权（如「场景库管理员」），请按 yudao 规范额外插入 system_role_menu。
