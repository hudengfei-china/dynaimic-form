-- ============================================================================
-- 修复中文乱码（二次 UTF-8 编码）
--
-- 背景：form_menu.sql / portal_theme.sql 早期缺少 SET NAMES utf8mb4，
--       Docker 初始化时连接默认 latin1，导致中文被按 latin1 字节重新编码为 UTF-8 存入，
--       页面显示为「è¡¨å•æ¨¡æ¿」这类乱码。
-- 适用：已用旧版脚本初始化过、菜单名显示乱码的数据库。新库已修复源文件，无需执行。
-- 执行：docker exec -i dynamic-form-mysql mysql -uroot -p123456 --default-character-set=utf8mb4 \
--         ruoyi-vue-pro-jdk8 < backend/sql/mysql/fix_menu_encoding.sql
-- ============================================================================

SET NAMES utf8mb4;
USE `ruoyi-vue-pro-jdk8`;

-- 1. 表单设计器菜单（90000 段）
UPDATE system_menu SET name='表单模板' WHERE id=90001;
UPDATE system_menu SET name='表单数据' WHERE id=90002;
UPDATE system_menu SET name='表单字典' WHERE id=90003;
UPDATE system_menu SET name='业务填写' WHERE id=90004;
UPDATE system_menu SET name='模板查询' WHERE id=90011;
UPDATE system_menu SET name='模板新增' WHERE id=90012;
UPDATE system_menu SET name='模板修改' WHERE id=90013;
UPDATE system_menu SET name='模板删除' WHERE id=90014;
UPDATE system_menu SET name='数据查询' WHERE id=90021;
UPDATE system_menu SET name='数据新增' WHERE id=90022;
UPDATE system_menu SET name='数据修改' WHERE id=90023;
UPDATE system_menu SET name='数据删除' WHERE id=90024;
UPDATE system_menu SET name='提交审批' WHERE id=90025;
UPDATE system_menu SET name='字典查询' WHERE id=90031;
UPDATE system_menu SET name='字典新增' WHERE id=90032;
UPDATE system_menu SET name='字典修改' WHERE id=90033;
UPDATE system_menu SET name='字典删除' WHERE id=90034;

-- 2. 门户主题
UPDATE system_portal_theme SET name='默认门户', remark='内置默认主题' WHERE id=1;
UPDATE system_portal_theme SET name='蓝色门户', remark='内置蓝色门户主题' WHERE id=2;

-- 验证：以下查询应无返回行
-- SELECT id,name FROM system_menu WHERE HEX(name) LIKE 'C3%' AND name REGEXP '[èåäÃÂ]';
