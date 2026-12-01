-- 多门户主题配置表（P4A；前端当前使用内置预设，本表供后续后端下发扩展）
-- Docker 初始化连接默认 latin1，显式设 utf8mb4 避免中文被二次编码。
SET NAMES utf8mb4;

DROP TABLE IF EXISTS `system_portal_theme`;
CREATE TABLE `system_portal_theme`
(
    `id`          BIGINT       NOT NULL COMMENT '主键',
    `theme_key`   VARCHAR(64)  NOT NULL COMMENT '主题标识，对应前端 PortalTheme.id',
    `name`        VARCHAR(100) NOT NULL COMMENT '主题名称',
    `name_i18n`   VARCHAR(255)          DEFAULT NULL COMMENT '主题名称 i18n key',
    `layout`      VARCHAR(64)  NOT NULL DEFAULT 'sidebar-nav' COMMENT '布局值',
    `theme_json`  LONGTEXT              DEFAULT NULL COMMENT '主题配置 JSON',
    `variables_json` LONGTEXT           DEFAULT NULL COMMENT 'CSS 变量 JSON',
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '0 启用 / 1 停用',
    `sort`        INT          NOT NULL DEFAULT 0 COMMENT '排序',
    `remark`      VARCHAR(500)          DEFAULT NULL COMMENT '备注',
    `creator`     VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME              DEFAULT NULL COMMENT '创建时间',
    `updater`     VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME              DEFAULT NULL COMMENT '更新时间',
    `deleted`     BIT(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_spt_key` (`theme_key`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='门户主题配置';

INSERT INTO `system_portal_theme`
(`id`, `theme_key`, `name`, `name_i18n`, `layout`, `theme_json`, `variables_json`, `status`, `sort`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
VALUES
(1, 'default', '默认门户', 'setting.portalTheme.default', 'sidebar-nav', '{}', '{}', 0, 1, '内置默认主题', 'admin', NOW(), 'admin', NOW(), b'0'),
(2, 'portal-blue', '蓝色门户', 'setting.portalTheme.portalBlue', 'header-nav', '{}', '{}', 0, 2, '内置蓝色门户主题', 'admin', NOW(), 'admin', NOW(), b'0');
