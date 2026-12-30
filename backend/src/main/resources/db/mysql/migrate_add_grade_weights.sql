-- 仅用于从旧版成绩管理系统升级、保留既有 Docker 数据卷的场景。
-- 全新安装会直接由 schema.sql 创建带默认值的权重列，无需执行本文件。
-- 执行示例：
--   docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" gradeflow' < migrate_add_grade_weights.sql
-- 已有教学班与成绩全部按默认平时 40% / 期末 60% 保留，原总评无需重新计算。

ALTER TABLE offering
    ADD COLUMN usual_weight DECIMAL(5,2) NOT NULL DEFAULT 40.00 AFTER status,
    ADD COLUMN exam_weight DECIMAL(5,2) NOT NULL DEFAULT 60.00 AFTER usual_weight,
    ADD CONSTRAINT ck_offering_usual_weight CHECK (usual_weight BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_offering_exam_weight CHECK (exam_weight BETWEEN 0 AND 100),
    ADD CONSTRAINT ck_offering_weights_sum CHECK (usual_weight + exam_weight = 100);

-- 调整考核比例属于整班成绩重算，需要在同一审计表中留存 WEIGHT 类型记录。
ALTER TABLE grade_audit_log
    DROP CHECK ck_audit_action,
    ADD CONSTRAINT ck_audit_action CHECK (action IN ('UPDATE', 'PUBLISH', 'UNLOCK', 'WEIGHT'));
