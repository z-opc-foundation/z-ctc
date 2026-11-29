-- =============================================================================
-- z-ctc 数据权限规则 (data-rule) SQL (MySQL 8.0)
--
-- 1 张表:
--   z_ctc_data_rule  数据权限规则 (谁 × 对哪个数据对象 × 什么范围)
--
-- 铁律: ctc 只存规则与分发, 不求值 — ALL/DEPT/SELF 语义与 CUSTOM SpEL 模板
-- 都由业务板块拿规则后自行求值。
-- 数据对象客体登记来自板块资产上报 (z_ctc_asset_data_object, 2026-11-29)。
--
-- 对应实体:
--   DataRuleDO (z-ctc-core/domain/entity)
-- =============================================================================

CREATE TABLE IF NOT EXISTS `z_ctc_data_rule`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `tenant_code`   VARCHAR(64)  NULL COMMENT '租户编码 (空=平台级)',
    `app_code`      VARCHAR(64)  NOT NULL COMMENT '板块应用编码',
    `object_code`   VARCHAR(128) NOT NULL COMMENT '数据对象编码 (须已登记 z_ctc_asset_data_object)',
    `user_id`       VARCHAR(64)  NOT NULL COMMENT '用户标识 (与板块侧 userId 对齐)',
    `user_name`     VARCHAR(128) NULL COMMENT '用户姓名 (冗余展示)',
    `data_scope`    VARCHAR(16)  NOT NULL COMMENT '数据范围: ALL/DEPT/SELF/CUSTOM',
    `dept_ids`      VARCHAR(255) NULL COMMENT 'DEPT 范围的部门 ID 清单 (CSV, 语义由板块解释)',
    `custom_filter` VARCHAR(512) NULL COMMENT 'CUSTOM 范围的过滤模板 (SpEL 占位, 板块求值)',
    `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=停用 1=生效',
    `granted_by`    VARCHAR(64)  NULL COMMENT '授权人',
    `granted_name`  VARCHAR(128) NULL COMMENT '授权人姓名',
    `created_at`    DATETIME     NULL COMMENT '创建时间',
    `updated_at`    DATETIME     NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_app_object_user` (`app_code`, `object_code`, `user_id`),
    KEY             `idx_app_user` (`app_code`, `user_id`, `status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT = '数据权限规则 (4A 存规则, 板块自行求值)';
