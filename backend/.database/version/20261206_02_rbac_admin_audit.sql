-- 在现有 RBAC 和工单表基础上执行，不修改历史基线，不自动提升任何账号。
-- 使用 MySQL 客户端执行整个文件；检查失败会 SIGNAL 报错。
DROP PROCEDURE IF EXISTS upgrade_rbac_admin_audit;
DELIMITER $$
CREATE PROCEDURE upgrade_rbac_admin_audit()
BEGIN
    DECLARE existing_admin BIGINT DEFAULT NULL;
    DECLARE new_admin BOOLEAN DEFAULT FALSE;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION BEGIN ROLLBACK; RESIGNAL; END;
    IF NOT EXISTS(SELECT 1 FROM user_role WHERE role_code='SUPER_ADMIN' AND built_in=1 AND enabled=1)
       OR NOT EXISTS(SELECT 1 FROM user_role WHERE role_code='USER' AND built_in=1 AND enabled=1) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='RBAC prerequisite missing: enabled built-in SUPER_ADMIN and USER required';
    END IF;
    IF EXISTS(SELECT 1 FROM user_role WHERE role_code='ADMIN' AND (built_in<>1 OR enabled<>1))
       OR EXISTS(SELECT 1 FROM user_role WHERE role_name='普通管理员' AND role_code<>'ADMIN') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='ADMIN role conflicts with existing role; inspect before upgrading';
    END IF;
    IF (SELECT COUNT(*) FROM user_permission WHERE code IN ('admin:access','dashboard:read'))<>2 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='RBAC prerequisite missing: admin:access and dashboard:read catalog entries required';
    END IF;
    IF NOT EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='t_requirement') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Apply 20261206_01_requirement.sql first';
    END IF;
    IF EXISTS(SELECT 1 FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name='t_user_authorization_audit') THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Authorization audit table already exists; migration may already be applied';
    END IF;
    SET new_admin = NOT EXISTS(SELECT 1 FROM user_role WHERE role_code='ADMIN');
    START TRANSACTION;
    INSERT IGNORE INTO user_permission(code,name,module) VALUES
      ('requirement:read','查看工单','需求工单'),
      ('requirement:create','创建及代登记','需求工单'),
      ('requirement:organize','整理发布需求','需求工单'),
      ('requirement:assign','优先级与需求负责人','需求工单'),
      ('requirement:plan','评估与开发排期','需求工单'),
      ('requirement:develop','开发及交付','需求工单'),
      ('requirement:close','驳回及取消','需求工单'),
      ('requirement:comment','评论及补充说明','需求工单');
    IF new_admin THEN
        INSERT INTO user_role(role_code,role_name,built_in,description,enabled)
          VALUES('ADMIN','普通管理员',1,'按上帝管理员配置的业务权限处理后台事务',1);
        SET existing_admin=LAST_INSERT_ID();
        INSERT INTO user_role_permission(role_id,permission_id)
          SELECT existing_admin,id FROM user_permission WHERE code IN
          ('admin:access','dashboard:read','requirement:read','requirement:create','requirement:organize',
           'requirement:assign','requirement:plan','requirement:develop','requirement:close','requirement:comment');
    END IF;
    -- 权限目录更新后刷新现有后台会话；不改变任何账号的角色关系。
    UPDATE user_account SET auth_version=auth_version+1 WHERE id IN
      (SELECT user_id FROM user_account_role ur JOIN user_role r ON r.id=ur.role_id WHERE r.role_code IN ('SUPER_ADMIN','ADMIN'));
    COMMIT;
END$$
DELIMITER ;
CALL upgrade_rbac_admin_audit();
DROP PROCEDURE upgrade_rbac_admin_audit;

CREATE TABLE t_user_authorization_audit (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '审计编号',
    operator_id BIGINT UNSIGNED NULL COMMENT '操作者，空表示注册或系统初始化',
    operator_name VARCHAR(255) NULL COMMENT '操作人名称快照',
    action VARCHAR(64) NOT NULL COMMENT '授权操作类型',
    target_type VARCHAR(32) NOT NULL COMMENT 'USER或ROLE',
    target_id BIGINT UNSIGNED NOT NULL COMMENT '目标编号，历史记录不随目标删除',
    before_value JSON NULL COMMENT '修改前的角色元数据、角色编号或权限编码',
    after_value JSON NULL COMMENT '修改后的角色元数据、角色编号或权限编码',
    trace_id VARCHAR(64) NULL COMMENT '请求追踪编号',
    create_time DATETIME(6) NOT NULL COMMENT '操作时间',
    PRIMARY KEY(id),
    KEY idx_authorization_audit_time(create_time,id),
    KEY idx_authorization_audit_operator(operator_id,create_time),
    KEY idx_authorization_audit_target(target_type,target_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='授权成功审计，只追加';
