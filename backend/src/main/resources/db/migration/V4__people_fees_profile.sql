-- Shared person ID counter (was student-only)
RENAME TABLE student_number_counter TO person_number_counter;

CREATE TABLE teacher (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    teacher_number  VARCHAR(9)   NOT NULL,
    first_name      VARCHAR(128) NOT NULL,
    last_name       VARCHAR(128) NOT NULL,
    email           VARCHAR(128) NULL,
    phone           VARCHAR(64)  NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_teacher_number UNIQUE (teacher_number)
);

CREATE TABLE parent_guardian (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_number   VARCHAR(9)   NOT NULL,
    first_name      VARCHAR(128) NOT NULL,
    last_name       VARCHAR(128) NOT NULL,
    email           VARCHAR(128) NULL,
    phone           VARCHAR(64)  NULL,
    relationship    VARCHAR(64)  NULL,
    created_at      TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_parent_number UNIQUE (parent_number)
);

CREATE TABLE student_guardian (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id         BIGINT  NOT NULL,
    parent_id          BIGINT  NOT NULL,
    relationship       VARCHAR(64) NULL,
    primary_contact    BOOLEAN NOT NULL DEFAULT FALSE,
    financially_responsible BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_sg_student FOREIGN KEY (student_id) REFERENCES student (id),
    CONSTRAINT fk_sg_parent FOREIGN KEY (parent_id) REFERENCES parent_guardian (id),
    CONSTRAINT uk_student_parent UNIQUE (student_id, parent_id)
);

CREATE TABLE teaching_assignment (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    teacher_id       BIGINT NOT NULL,
    school_class_id  BIGINT NOT NULL,
    subject_id       BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_ta_teacher FOREIGN KEY (teacher_id) REFERENCES teacher (id),
    CONSTRAINT fk_ta_class FOREIGN KEY (school_class_id) REFERENCES school_class (id),
    CONSTRAINT fk_ta_subject FOREIGN KEY (subject_id) REFERENCES subject (id),
    CONSTRAINT fk_ta_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT uk_ta UNIQUE (teacher_id, school_class_id, subject_id, academic_year_id)
);

CREATE TABLE assessment_result (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id       BIGINT NOT NULL,
    school_class_id  BIGINT NOT NULL,
    subject_id       BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    period_label     VARCHAR(64) NOT NULL,
    score            DECIMAL(6,2) NOT NULL,
    max_score        DECIMAL(6,2) NOT NULL DEFAULT 20.00,
    teacher_id       BIGINT NULL,
    recorded_at      TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_ar_student FOREIGN KEY (student_id) REFERENCES student (id),
    CONSTRAINT fk_ar_class FOREIGN KEY (school_class_id) REFERENCES school_class (id),
    CONSTRAINT fk_ar_subject FOREIGN KEY (subject_id) REFERENCES subject (id),
    CONSTRAINT fk_ar_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT fk_ar_teacher FOREIGN KEY (teacher_id) REFERENCES teacher (id)
);

CREATE TABLE fee_category (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(32)  NOT NULL,
    name        VARCHAR(128) NOT NULL,
    description VARCHAR(512) NULL,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_fee_category_code UNIQUE (code)
);

CREATE TABLE fee_structure (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    fee_category_id   BIGINT NOT NULL,
    academic_year_id  BIGINT NOT NULL,
    grade_level_id    BIGINT NULL,
    school_class_id   BIGINT NULL,
    amount            DECIMAL(12,2) NOT NULL,
    currency          VARCHAR(8) NOT NULL DEFAULT 'XAF',
    label             VARCHAR(128) NOT NULL,
    CONSTRAINT fk_fs_cat FOREIGN KEY (fee_category_id) REFERENCES fee_category (id),
    CONSTRAINT fk_fs_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT fk_fs_grade FOREIGN KEY (grade_level_id) REFERENCES grade_level (id),
    CONSTRAINT fk_fs_class FOREIGN KEY (school_class_id) REFERENCES school_class (id)
);

CREATE TABLE student_charge (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id        BIGINT NOT NULL,
    academic_year_id  BIGINT NOT NULL,
    fee_category_id   BIGINT NOT NULL,
    label             VARCHAR(128) NOT NULL,
    amount_due        DECIMAL(12,2) NOT NULL,
    currency          VARCHAR(8) NOT NULL DEFAULT 'XAF',
    created_at        TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_sc_student FOREIGN KEY (student_id) REFERENCES student (id),
    CONSTRAINT fk_sc_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT fk_sc_cat FOREIGN KEY (fee_category_id) REFERENCES fee_category (id)
);

CREATE TABLE payment (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id        BIGINT NOT NULL,
    academic_year_id  BIGINT NOT NULL,
    fee_category_id   BIGINT NOT NULL,
    amount            DECIMAL(12,2) NOT NULL,
    currency          VARCHAR(8) NOT NULL DEFAULT 'XAF',
    paid_at           TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    method            VARCHAR(32) NULL,
    note              VARCHAR(512) NULL,
    recorded_by       VARCHAR(64) NULL,
    CONSTRAINT fk_pay_student FOREIGN KEY (student_id) REFERENCES student (id),
    CONSTRAINT fk_pay_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT fk_pay_cat FOREIGN KEY (fee_category_id) REFERENCES fee_category (id)
);

ALTER TABLE app_user ADD COLUMN display_name VARCHAR(128) NULL;
ALTER TABLE app_user ADD COLUMN theme VARCHAR(32) NOT NULL DEFAULT 'forest';
ALTER TABLE app_user ADD COLUMN avatar_path VARCHAR(512) NULL;

INSERT INTO fee_category (code, name, description) VALUES
    ('TUITION', 'School fees (tuition)', 'Main academic year school fees'),
    ('EXAM', 'Exam fees', 'Payment for examinations'),
    ('BUS', 'Bus fees', 'Transport / bus service'),
    ('SPECIAL_CLASS', 'Special classes', 'Extra or special class fees');

-- Default tuition by grade for active year 2026-2027 (XAF)
INSERT INTO fee_structure (fee_category_id, academic_year_id, grade_level_id, school_class_id, amount, currency, label)
SELECT fc.id, ay.id, gl.id, NULL,
       CASE gl.code
           WHEN 'NUR1' THEN 80000
           WHEN 'NUR2' THEN 80000
           WHEN 'CL1' THEN 80000
           WHEN 'CL2' THEN 80000
           WHEN 'CL3' THEN 85000
           WHEN 'CL4' THEN 85000
           WHEN 'CL5' THEN 90000
           WHEN 'CL6' THEN 120000
           ELSE 80000
       END,
       'XAF',
       CONCAT(gl.name, ' tuition ', ay.code)
FROM fee_category fc
CROSS JOIN academic_year ay
CROSS JOIN grade_level gl
WHERE fc.code = 'TUITION' AND ay.code = '2026-2027';

INSERT IGNORE INTO subject (code, name, description, active) VALUES
    ('MATH', 'Mathematics', 'Core mathematics', TRUE),
    ('ENG', 'English', 'English language', TRUE),
    ('FR', 'French', 'French language', TRUE),
    ('SCI', 'Science', 'General science', TRUE),
    ('SST', 'Social Studies', 'Social studies', TRUE),
    ('ART', 'Arts', 'Arts and crafts', TRUE),
    ('PE', 'Physical Education', 'Sports and PE', TRUE);
