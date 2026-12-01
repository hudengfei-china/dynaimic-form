-- ============================================================================
-- 字典来源隔离迁移：system_dict_type 增加 source 列
-- 来源：dtps dfcv-dtps-form-biz/doc/form_designer_mysql.sql（迁移 V8）
-- ============================================================================
--  背景：场景业务字典（/form/dict/**）与系统管理「字典管理」共用 system_dict_type /
--        system_dict_data 两张表。两者业务上必须隔离：
--        · 公共字典（COMMON）系统管理维护，所有模块可见可引用；
--        · 表单设计器建的字典（FORM_DESIGNER）只在「场景业务字典」菜单可见，
--          系统管理的字典接口查不到（分页/下拉/字典项列表一律按 source 过滤）。
--
--  隔离是【单侧】的：过滤只加在「公共字典」的查询入口（DictTypeMapper#selectPage/#selectList、
--        DictDataMapper#selectPage）；设计器侧不限制 source，公共字典在设计器里仍可见可引用。
--
--  存量数据：一律回填为 COMMON（加列前它们都是「公共字典」语义，回填后行为不变）。
--  代码侧兜底：source 为 NULL 也按 COMMON 处理。
--
--  幂等：MySQL 不支持 ADD COLUMN IF NOT EXISTS，先按 information_schema 判断再执行。
-- ============================================================================

SET @ddl := (
    SELECT IF(COUNT(*) = 0,
              'ALTER TABLE `system_dict_type` ADD COLUMN `source` VARCHAR(32) NOT NULL DEFAULT ''COMMON'' '
              'COMMENT ''字典来源：COMMON 公共字典 / FORM_DESIGNER 表单设计器-数据字典'' AFTER `remark`, '
              'ADD KEY `idx_dict_type_source` (`source`)',
              'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'system_dict_type' AND COLUMN_NAME = 'source'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 存量回填：加列前就存在的字典全部是公共字典（DEFAULT 'COMMON' 已覆盖，这里显式再兜一次）
UPDATE `system_dict_type` SET `source` = 'COMMON' WHERE `source` IS NULL OR `source` = '';

-- 存量纠正：加 source 列之前，场景业务字典用 remark 前缀 [FORM_DESIGNER] 标记来源。
-- 把这批字典的 source 改回 FORM_DESIGNER，保证它们不出现在系统管理「字典管理」里。
UPDATE `system_dict_type` SET `source` = 'FORM_DESIGNER'
WHERE `remark` LIKE '[FORM_DESIGNER]%';

-- 校验：
-- SHOW COLUMNS FROM system_dict_type LIKE 'source';
-- SELECT `source`, COUNT(*) FROM system_dict_type WHERE deleted = 0 GROUP BY `source`;
