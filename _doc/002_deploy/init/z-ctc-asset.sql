-- =============================================================================
-- z-ctc 板块资产上报 (asset) SQL (MySQL 8.0 + Druid 1.2.18)
--
-- 2 张表:
--   z_ctc_asset_app          板块资产台账 (各板块最近一次上报的总账, 按 app_code 幂等)
--   z_ctc_asset_data_object  板块数据对象登记 (数据权限客体, 字段落 fields_json)
--
-- 明细不在本文件:
--   菜单 → z_ctc_app_menu (source_type=REPORT, 由上报 upsert)
--   接口/数据对象权限点 → z_ctc_spc_resource (type=3/2, description='asset-report')
--
-- 对应实体:
--   AssetAppDO         (z-ctc-core/domain/entity)
--   AssetDataObjectDO  (z-ctc-core/domain/entity)
-- =============================================================================

-- 板块资产台账
CREATE TABLE IF NOT EXISTS `z_ctc_asset_app`
(
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `domain_code`      VARCHAR(64)  NOT NULL COMMENT '板块所属域编码 (如 z-task)',
    `app_code`         VARCHAR(64)  NOT NULL COMMENT '应用编码 (全局唯一)',
    `app_name`         VARCHAR(128) NOT NULL DEFAULT '' COMMENT '应用名称',
    `protocol_version` VARCHAR(16)  NOT NULL DEFAULT '1.0' COMMENT '协议版本',
    `menu_count`       INT          NOT NULL DEFAULT 0 COMMENT '最近上报菜单数',
    `api_count`        INT          NOT NULL DEFAULT 0 COMMENT '最近上报接口数',
    `data_object_count` INT         NOT NULL DEFAULT 0 COMMENT '最近上报数据对象数',
    `last_reported_at` DATETIME     NULL COMMENT '最近上报时间',
    `status`           TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=停用 1=启用',
    `created_at`       DATETIME     NULL COMMENT '创建时间',
    `updated_at`       DATETIME     NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_app_code` (`app_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT = '板块资产台账 (4A 各板块自上报)';

-- 板块数据对象登记 (数据权限客体)
CREATE TABLE IF NOT EXISTS `z_ctc_asset_data_object`
(
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `domain_code`  VARCHAR(64)  NOT NULL COMMENT '板块所属域编码',
    `app_code`     VARCHAR(64)  NOT NULL COMMENT '应用编码',
    `object_code`  VARCHAR(128) NOT NULL COMMENT '对象编码 (在 app 内唯一, 如 z_task_task)',
    `object_name`  VARCHAR(128) NOT NULL DEFAULT '' COMMENT '对象名',
    `description`  VARCHAR(500) NULL COMMENT '描述',
    `fields_json`  TEXT         NULL COMMENT '字段描述清单 (JSON 数组: fieldCode/fieldName/dataType/description)',
    `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=停用 1=启用',
    `reported_at`  DATETIME     NULL COMMENT '最近上报时间',
    `created_at`   DATETIME     NULL COMMENT '创建时间',
    `updated_at`   DATETIME     NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_app_object_code` (`app_code`, `object_code`),
    KEY            `idx_domain_code` (`domain_code`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT = '板块数据对象登记 (数据权限客体)';
