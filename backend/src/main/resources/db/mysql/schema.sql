SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS grade_audit_log;
DROP TABLE IF EXISTS grade_attempt;
DROP TABLE IF EXISTS grades;
DROP TABLE IF EXISTS enrollment;
DROP TABLE IF EXISTS offering_class;
DROP TABLE IF EXISTS offering;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS semester;
DROP TABLE IF EXISTS student;
DROP TABLE IF EXISTS teacher;
DROP TABLE IF EXISTS class_group;
DROP TABLE IF EXISTS major;
DROP TABLE IF EXISTS sys_user;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    real_name VARCHAR(50) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    must_change_password TINYINT(1) NOT NULL DEFAULT 0,
    last_login_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE major (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(80) NOT NULL UNIQUE,
    duration_years INT NOT NULL DEFAULT 4,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE class_group (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    major_id BIGINT NOT NULL,
    name VARCHAR(80) NOT NULL,
    grade_year INT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_class_major_name UNIQUE (major_id, name),
    CONSTRAINT fk_class_major FOREIGN KEY (major_id) REFERENCES major(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE student (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    student_no VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    gender VARCHAR(10) NOT NULL,
    class_id BIGINT NOT NULL,
    enrollment_year INT NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_student_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_student_class FOREIGN KEY (class_id) REFERENCES class_group(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE teacher (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    teacher_no VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL,
    title VARCHAR(50),
    department VARCHAR(80),
    phone VARCHAR(30),
    email VARCHAR(100),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_teacher_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE semester (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_current TINYINT(1) NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_semester_dates CHECK (end_date > start_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE course (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    credit DECIMAL(4,1) NOT NULL,
    hours INT NOT NULL,
    category VARCHAR(30) NOT NULL,
    department VARCHAR(80),
    description VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_course_credit CHECK (credit > 0 AND credit <= 20),
    CONSTRAINT ck_course_hours CHECK (hours >= 8 AND hours <= 300)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE offering (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    course_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    usual_weight DECIMAL(5,2) NOT NULL DEFAULT 40.00,
    exam_weight DECIMAL(5,2) NOT NULL DEFAULT 60.00,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_offering_course FOREIGN KEY (course_id) REFERENCES course(id),
    CONSTRAINT fk_offering_teacher FOREIGN KEY (teacher_id) REFERENCES teacher(id),
    CONSTRAINT fk_offering_semester FOREIGN KEY (semester_id) REFERENCES semester(id),
    CONSTRAINT ck_offering_status CHECK (status IN ('DRAFT', 'PUBLISHED')),
    CONSTRAINT ck_offering_usual_weight CHECK (usual_weight BETWEEN 0 AND 100),
    CONSTRAINT ck_offering_exam_weight CHECK (exam_weight BETWEEN 0 AND 100),
    CONSTRAINT ck_offering_weights_sum CHECK (usual_weight + exam_weight = 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE offering_class (
    offering_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,
    PRIMARY KEY (offering_id, class_id),
    CONSTRAINT fk_oc_offering FOREIGN KEY (offering_id) REFERENCES offering(id) ON DELETE CASCADE,
    CONSTRAINT fk_oc_class FOREIGN KEY (class_id) REFERENCES class_group(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE enrollment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    offering_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_enrollment UNIQUE (student_id, offering_id),
    CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id) REFERENCES student(id),
    CONSTRAINT fk_enrollment_offering FOREIGN KEY (offering_id) REFERENCES offering(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE grades (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL UNIQUE,
    usual_score DECIMAL(5,2),
    exam_score DECIMAL(5,2),
    total_score DECIMAL(5,2),
    grade_point DECIMAL(3,2),
    entered_by BIGINT NOT NULL,
    entered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_grade_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollment(id) ON DELETE CASCADE,
    CONSTRAINT fk_grade_entered_by FOREIGN KEY (entered_by) REFERENCES sys_user(id),
    CONSTRAINT ck_grade_usual CHECK (usual_score BETWEEN 0 AND 100),
    CONSTRAINT ck_grade_exam CHECK (exam_score BETWEEN 0 AND 100),
    CONSTRAINT ck_grade_total CHECK (total_score BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 补考、重修是在初修成绩之外追加的独立考核历史。
-- 补考无平时分，仅按考试成绩的100%计分；重修应按课程教学班权重重新完成全过程考核。
CREATE TABLE grade_attempt (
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

CREATE TABLE grade_audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    grade_id BIGINT NULL,
    offering_id BIGINT NOT NULL,
    action VARCHAR(20) NOT NULL,
    old_score DECIMAL(5,2),
    new_score DECIMAL(5,2),
    reason VARCHAR(500) NOT NULL,
    operator_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_grade FOREIGN KEY (grade_id) REFERENCES grades(id) ON DELETE SET NULL,
    CONSTRAINT fk_audit_offering FOREIGN KEY (offering_id) REFERENCES offering(id) ON DELETE CASCADE,
    CONSTRAINT fk_audit_operator FOREIGN KEY (operator_id) REFERENCES sys_user(id),
    CONSTRAINT ck_audit_action CHECK (action IN ('UPDATE', 'PUBLISH', 'UNLOCK', 'WEIGHT', 'MAKEUP', 'RETAKE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_student_class ON student(class_id);
CREATE INDEX idx_teacher_dept ON teacher(department);
CREATE INDEX idx_course_category ON course(category);
CREATE INDEX idx_offering_semester ON offering(semester_id);
CREATE INDEX idx_offering_teacher ON offering(teacher_id);
CREATE INDEX idx_offering_course ON offering(course_id);
CREATE INDEX idx_enrollment_offering ON enrollment(offering_id);
CREATE INDEX idx_attempt_enrollment ON grade_attempt(enrollment_id);
CREATE INDEX idx_attempt_entered_by ON grade_attempt(entered_by);
CREATE INDEX idx_audit_offering ON grade_audit_log(offering_id);
CREATE INDEX idx_audit_operator ON grade_audit_log(operator_id);
