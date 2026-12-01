-- ============================================================================
-- 表单设计器菜单收敛（已有数据库专用）
--
-- 用户要求：表单设计器只显示「表单模板」「表单字典」两个子菜单。
-- 做法：把「表单数据」(90002) 与「业务填写」(90004) 设为不可见（visible=0），
--       **不删除菜单行、不删除角色授权**，保留 form:data:* 权限与以下静态路由：
--         /form-data/:id            表单数据列表（由模板页「数据」入口进入）
--         /form-data/:id/create     新增数据（BPM 自定义表单提交路径）
--         /form-data/:id/detail/:dataId  数据详情（BPM 审批回显路径）
--         /form-fill/index          业务填写页（如需使用可直接访问）
--       这样左侧只显示两个菜单，而审批链路与数据 CRUD 不受影响。
--
-- 与 dtps 对齐：dtps 表单设计器同样只有「模板列表」「场景业务字典」两个可见子菜单，
--              数据入口是模板列表页上的按钮权限，而非独立一级菜单。
--
-- 幂等：可重复执行。执行菜单管理页刷新后即可看到效果（前端路由由后端菜单驱动）。
-- 执行方式：
--   docker exec -i dynamic-form-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 \
--     ruoyi-vue-pro-jdk8 < backend/sql/mysql/form_menu_trim.sql
-- ============================================================================

SET NAMES utf8mb4;

UPDATE system_menu
   SET visible = b'0', always_show = b'0'
 WHERE id IN (90002, 90004)
   AND deleted = b'0';

-- 执行后核对：应只返回 90001 表单模板 / 90003 表单字典 两行
-- SELECT id, name, path, component, visible FROM system_menu
--  WHERE parent_id = 90000 AND type = 2 AND deleted = b'0' ORDER BY sort;
