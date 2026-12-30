-- 已有 Docker 数据卷原地升级：增加补考/重修历史表与审计动作，不清空原有学籍、成绩和审计。
-- 执行示例（PowerShell）：
--   Get-Content -Raw -Encoding UTF8 backend/src/main/resources/db/mysql/migrate_add_grade_remedial.sql |
--     docker compose exec -T mysql sh -c 'mysql -ugradeflow -p"$MYSQL_PASSWORD" --default-character-set=utf8mb4 gradeflow'
-- 全新安装直接执行 schema.sql，无需本脚本。

CREATE TABLE IF NOT EXISTS grade_attempt (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    attempt_type VARCHAR(20) NOT NULL,
    attempt_no INT NOT NULL,
    usual_score DECIMAL(5,2),
    exam_score DECIMAL(5,2) NOT NULL,
    usual_weight DECIMAL(5,2) NOT NULL,
    exam_weight DECIMAL(5,2) NOT NULL,
    total_score DECIMAL(5,2) NOT NULL,
    grade_point DECIMAL(3,2) NOT NULL,
    entered_by BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_grade_attempt UNIQUE (enrollment_id, attempt_type, attempt_no),
    CONSTRAINT fk_attempt_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollment(id) ON DELETE CASCADE,
    CONSTRAINT fk_attempt_entered_by FOREIGN KEY (entered_by) REFERENCES sys_user(id),
    CONSTRAINT ck_attempt_type CHECK (attempt_type IN ('MAKEUP', 'RETAKE')),
    CONSTRAINT ck_attempt_no CHECK (attempt_no >= 1 AND (attempt_type <> 'MAKEUP' OR attempt_no = 1)),
    CONSTRAINT ck_attempt_exam CHECK (exam_score BETWEEN 0 AND 100),
    CONSTRAINT ck_attempt_total CHECK (total_score BETWEEN 0 AND 100),
    CONSTRAINT ck_attempt_mode CHECK (
        (attempt_type = 'MAKEUP' AND usual_score IS NULL AND usual_weight = 0 AND exam_weight = 100)
        OR
        (attempt_type = 'RETAKE' AND usual_score IS NOT NULL AND usual_score BETWEEN 0 AND 100
            AND usual_weight BETWEEN 0 AND 100 AND exam_weight BETWEEN 0 AND 100
            AND usual_weight + exam_weight = 100)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_attempt_entered_by ON grade_attempt(entered_by);

-- 旧数据卷保留原动作；CHECK 只扩展允许值。若约束名已被修改，请依据 SHOW CREATE TABLE 结果调整。
ALTER TABLE grade_audit_log
    DROP CHECK ck_audit_action,
    ADD CONSTRAINT ck_audit_action CHECK (action IN ('UPDATE', 'PUBLISH', 'UNLOCK', 'WEIGHT', 'MAKEUP', 'RETAKE'));
