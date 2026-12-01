-- ============================================================================
-- 轻定制动态表单 —— MySQL 初始化脚本
-- 来源：dtps dfcv-dtps-form-biz/doc/form_designer_mysql.sql
-- 适配：yudao BaseDO（creator/updater/create_time/update_time/deleted）+ Long 主键
-- 执行顺序：form_template → form_template_version → form_template_permission
--           → form_data → form_data_version
-- ============================================================================

SET NAMES utf8mb4;

DROP TABLE IF EXISTS `form_template`;
CREATE TABLE `form_template`
(
    `id`                   BIGINT       NOT NULL COMMENT '模板 ID',
    `code`                 VARCHAR(64)  NOT NULL COMMENT '表单编码，全局唯一（应用层校验）',
    `name`                 VARCHAR(100) NOT NULL COMMENT '模板名称',
    `category`             VARCHAR(64)           DEFAULT NULL COMMENT '分类',
    `status`               VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT / PUBLISHED / OFFLINE',
    `subject_type`         VARCHAR(20)  NOT NULL DEFAULT 'common' COMMENT 'scene 场景库课题 / common 通用',
    `current_version_id`   BIGINT                DEFAULT NULL COMMENT '当前上线版本 ID',
    `current_version`      VARCHAR(20)           DEFAULT NULL COMMENT '当前上线版本号，仅展示',
    `route`                VARCHAR(255)          DEFAULT NULL COMMENT '前端列表路由',
    `api_add`              VARCHAR(255)          DEFAULT NULL COMMENT '新增接口地址',
    `api_edit`             VARCHAR(255)          DEFAULT NULL COMMENT '编辑接口地址',
    `api_detail`           VARCHAR(255)          DEFAULT NULL COMMENT '详情接口地址',
    `api_list`             VARCHAR(255)          DEFAULT NULL COMMENT '列表接口地址',
    `conf`                 LONGTEXT              DEFAULT NULL COMMENT '设计器 conf JSON',
    `fields`               LONGTEXT              DEFAULT NULL COMMENT '表单项 JSON 字符串数组',
    `schema_json`          LONGTEXT              DEFAULT NULL COMMENT '【已废弃】旧版 schema JSON',
    `description`          VARCHAR(500)          DEFAULT NULL COMMENT '模板说明',
    `perms_json`           LONGTEXT              DEFAULT NULL COMMENT '权限矩阵 JSON',
    `process_definition_key` VARCHAR(64)         DEFAULT NULL COMMENT 'BPM 流程定义 key',
    `remark`               VARCHAR(500)          DEFAULT NULL COMMENT '备注',
    `creator`              VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`          DATETIME              DEFAULT NULL COMMENT '创建时间',
    `updater`              VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    `update_time`          DATETIME              DEFAULT NULL COMMENT '更新时间',
    `deleted`              BIT(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_ft_code` (`code`),
    KEY `idx_ft_status` (`status`),
    KEY `idx_ft_current_ver` (`current_version_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='表单模板';

DROP TABLE IF EXISTS `form_template_version`;
CREATE TABLE `form_template_version`
(
    `id`                  BIGINT       NOT NULL COMMENT '版本 ID',
    `template_id`         BIGINT       NOT NULL COMMENT '模板 ID',
    `template_code`       VARCHAR(64)           DEFAULT NULL COMMENT '模板编码冗余',
    `version`             VARCHAR(20)           DEFAULT NULL COMMENT '版本号',
    `status`              VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/APPROVING/PUBLISHED/HISTORY/REJECTED',
    `description`         VARCHAR(500)          DEFAULT NULL COMMENT '版本描述',
    `change_log`          VARCHAR(500)          DEFAULT NULL COMMENT '变更说明',
    `field_count`         INT                   DEFAULT 0 COMMENT '字段数量',
    `conf`                LONGTEXT              DEFAULT NULL COMMENT 'conf 快照',
    `fields`              LONGTEXT              DEFAULT NULL COMMENT '表单项快照',
    `schema_json`         LONGTEXT              DEFAULT NULL COMMENT '【已废弃】旧版 schema JSON',
    `address_json`        LONGTEXT              DEFAULT NULL COMMENT '路由/接口地址快照',
    `publish_time`        DATETIME              DEFAULT NULL COMMENT '发布时间',
    `publish_by`          VARCHAR(64)           DEFAULT NULL COMMENT '发布人',
    `process_instance_id` VARCHAR(64)           DEFAULT NULL COMMENT 'BPM 流程实例 ID',
    `creator`             VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`         DATETIME              DEFAULT NULL COMMENT '创建时间',
    `updater`             VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    `update_time`         DATETIME              DEFAULT NULL COMMENT '更新时间',
    `deleted`             BIT(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_ftv_template_id` (`template_id`, `status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='表单模板版本';

DROP TABLE IF EXISTS `form_template_permission`;
CREATE TABLE `form_template_permission`
(
    `id`          BIGINT      NOT NULL COMMENT '主键',
    `template_id` BIGINT      NOT NULL COMMENT '模板 ID',
    `role_code`   VARCHAR(64) NOT NULL COMMENT '角色编码',
    `can_view`    BIT(1)      NOT NULL DEFAULT b'0' COMMENT '是否可查看',
    `can_add`     BIT(1)      NOT NULL DEFAULT b'0' COMMENT '是否可新增',
    `can_edit`    BIT(1)      NOT NULL DEFAULT b'0' COMMENT '是否可编辑',
    `can_delete`  BIT(1)      NOT NULL DEFAULT b'0' COMMENT '是否可删除',
    `creator`     VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME    DEFAULT NULL COMMENT '创建时间',
    `updater`     VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME    DEFAULT NULL COMMENT '更新时间',
    `deleted`     BIT(1)      NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_ftp_template_id` (`template_id`),
    KEY `idx_ftp_role_code` (`role_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='表单模板角色权限';

DROP TABLE IF EXISTS `form_data`;
CREATE TABLE `form_data`
(
    `id`                  BIGINT       NOT NULL COMMENT '数据行 ID',
    `form_code`           VARCHAR(64)  NOT NULL COMMENT '模板编码',
    `form_template_id`    BIGINT                DEFAULT NULL COMMENT '模板 ID',
    `form_version_id`     BIGINT                DEFAULT NULL COMMENT '录入时模板版本 ID',
    `form_version`        VARCHAR(20)           DEFAULT NULL COMMENT '录入时模板版本号，仅展示',
    `data_json`           JSON         NOT NULL COMMENT '数据本体',
    `data_version_id`     BIGINT                DEFAULT NULL COMMENT '最新版本 ID',
    `data_ver_no`         INT          NOT NULL DEFAULT 1 COMMENT '最新数据版本号，仅展示',
    `approval_status`     VARCHAR(20)  NOT NULL DEFAULT 'SAVED' COMMENT 'SAVED/APPROVING/APPROVED/REJECTED',
    `process_instance_id` VARCHAR(64)           DEFAULT NULL COMMENT '最近一次审批流程实例 ID',
    `approval_remark`     VARCHAR(255)          DEFAULT NULL COMMENT '最近一次审批意见',
    `creator`             VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`         DATETIME              DEFAULT NULL COMMENT '创建时间',
    `updater`             VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    `update_time`         DATETIME              DEFAULT NULL COMMENT '更新时间',
    `deleted`             BIT(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    KEY `idx_fd_form_code` (`form_code`, `deleted`),
    KEY `idx_fd_form_ver_id` (`form_version_id`),
    KEY `idx_fd_data_ver_id` (`data_version_id`),
    KEY `idx_fd_tpl` (`form_template_id`, `deleted`),
    KEY `idx_fd_approval` (`form_code`, `approval_status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='表单数据行';

DROP TABLE IF EXISTS `form_data_version`;
CREATE TABLE `form_data_version`
(
    `id`                  BIGINT       NOT NULL COMMENT '版本 ID',
    `data_id`             BIGINT       NOT NULL COMMENT '数据行 ID',
    `form_template_id`    BIGINT                DEFAULT NULL COMMENT '模板 ID',
    `form_code`           VARCHAR(64)           DEFAULT NULL COMMENT '模板编码快照',
    `ver_no`              INT          NOT NULL COMMENT '行级版本号',
    `change_type`         VARCHAR(20)  NOT NULL COMMENT '新增/修改/变更',
    `snapshot_json`       JSON         NOT NULL COMMENT '完整数据快照',
    `labels_json`         TEXT                  DEFAULT NULL COMMENT '显示文案快照',
    `approve_status`      VARCHAR(20)  NOT NULL DEFAULT 'APPROVED' COMMENT 'SAVED/APPROVING/APPROVED/REJECTED',
    `approval_remark`     VARCHAR(255)          DEFAULT NULL COMMENT '审批意见',
    `process_instance_id` VARCHAR(64)           DEFAULT NULL COMMENT '送审流程实例 ID',
    `submit_by`           VARCHAR(64)           DEFAULT NULL COMMENT '提交人',
    `submit_time`         DATETIME              DEFAULT NULL COMMENT '提交时间',
    `approve_by`          VARCHAR(64)           DEFAULT NULL COMMENT '终审人',
    `approve_time`        DATETIME              DEFAULT NULL COMMENT '审批结果回写时间',
    `creator`             VARCHAR(64)           DEFAULT NULL COMMENT '创建人',
    `create_time`         DATETIME              DEFAULT NULL COMMENT '创建时间',
    `updater`             VARCHAR(64)           DEFAULT NULL COMMENT '更新人',
    `update_time`         DATETIME              DEFAULT NULL COMMENT '更新时间',
    `deleted`             BIT(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fdv_data_ver` (`data_id`, `ver_no`),
    KEY `idx_fdv_form_code` (`form_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='表单数据版本快照';
