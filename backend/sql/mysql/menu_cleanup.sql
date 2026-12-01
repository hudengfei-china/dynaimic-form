-- ============================================================================
-- 菜单收敛脚本（已有数据库专用）
--
-- 目的：把左侧菜单收敛到四个顶级菜单，与 dtps 的菜单体系保持一致：
--   1. 系统管理   id=1      /system
--   2. 基础设施   id=2      /infra
--   3. 表单设计器 id=90000  /form-designer   （本项目 ID 段，展示属性对齐 dtps）
--   4. 工作流程   id=148    /bpm
--
-- 适用场景：已经用旧版 01-ruoyi-vue-pro.sql 初始化过数据库、希望就地收敛的库。
-- 全新数据库无需执行：01-ruoyi-vue-pro.sql 已只保留 系统管理 / 基础设施 / 工作流程，
-- 表单设计器由 04-form_menu.sql 插入。
--
-- 注意：本脚本会删除上述四棵菜单树之外的**所有**菜单及子菜单（含自定义新增的），
--       请先确认无需保留其它菜单，再执行。脚本可重复执行（幂等）。
-- 执行方式：mysql -h127.0.0.1 -P3308 -uroot -p ruoyi-vue-pro-jdk8 < menu_cleanup.sql
-- ============================================================================

START TRANSACTION;

-- 1. 收集需要废弃的菜单：除四个目标顶级菜单外的所有顶级菜单及其全部后代
DROP TEMPORARY TABLE IF EXISTS tmp_obsolete_menu;
CREATE TEMPORARY TABLE tmp_obsolete_menu (
  id BIGINT NOT NULL PRIMARY KEY
);

INSERT INTO tmp_obsolete_menu (id)
WITH RECURSIVE obsolete_tree AS (
  SELECT id
  FROM system_menu
  WHERE parent_id = 0
    AND id NOT IN (1, 2, 148, 90000)
  UNION ALL
  SELECT m.id
  FROM system_menu m
  JOIN obsolete_tree t ON m.parent_id = t.id
)
SELECT id FROM obsolete_tree;

-- 2. 删除废弃菜单
DELETE sm FROM system_menu sm
JOIN tmp_obsolete_menu t ON sm.id = t.id;

-- 3. 清理角色授权中的孤儿记录
--    a. 指向本次废弃菜单的授权
DELETE srm FROM system_role_menu srm
JOIN tmp_obsolete_menu t ON srm.menu_id = t.id;

--    b. 指向早已不存在的菜单的历史遗留授权（例如早期导入残留）
DELETE srm FROM system_role_menu srm
LEFT JOIN system_menu sm ON srm.menu_id = sm.id
WHERE sm.id IS NULL;

-- 4. 表单设计器菜单的展示属性与 dtps 对齐
--    dtps: name=表单设计器, sort=3, path=/form-designer, icon=ep:document
UPDATE system_menu
SET name = '表单设计器',
    sort = 3,
    path = '/form-designer',
    icon = 'ep:document'
WHERE id = 90000;

-- 5. 表单设计器只显示「表单模板」「表单字典」两个子菜单（与 dtps 对齐）。
--    菜单行与权限保留，只隐藏侧边栏入口；/form-data/**、/form-fill/index 静态路由仍可用。
UPDATE system_menu
SET visible = b'0',
    always_show = b'0'
WHERE id IN (90002, 90004)
  AND deleted = b'0';

DROP TEMPORARY TABLE IF EXISTS tmp_obsolete_menu;

COMMIT;

-- 执行后可核对：应只返回 4 行
-- SELECT id, name, sort, path, icon FROM system_menu WHERE parent_id = 0 AND deleted = b'0' ORDER BY sort;
