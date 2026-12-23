CREATE TABLE academic_year (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    code            VARCHAR(16)  NOT NULL,
    start_year      INT          NOT NULL,
    end_year        INT          NOT NULL,
    label           VARCHAR(64)  NOT NULL,
    start_date      DATE         NULL,
    end_date        DATE         NULL,
    active          BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_academic_year_code UNIQUE (code),
    CONSTRAINT uk_academic_year_start_year UNIQUE (start_year)
);

CREATE TABLE grade_level (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(16)  NOT NULL,
    name        VARCHAR(64)  NOT NULL,
    sort_order  INT          NOT NULL,
    CONSTRAINT uk_grade_level_code UNIQUE (code)
);

CREATE TABLE school_class (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    name              VARCHAR(64)  NOT NULL,
    academic_year_id  BIGINT       NOT NULL,
    grade_level_id    BIGINT       NOT NULL,
    capacity          INT          NULL,
    CONSTRAINT fk_school_class_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT fk_school_class_grade FOREIGN KEY (grade_level_id) REFERENCES grade_level (id),
    CONSTRAINT uk_school_class_year_name UNIQUE (academic_year_id, name)
);

CREATE TABLE subject (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    code         VARCHAR(32)  NOT NULL,
    name         VARCHAR(128) NOT NULL,
    description  VARCHAR(512) NULL,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_subject_code UNIQUE (code)
);

CREATE TABLE class_subject_assignment (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    school_class_id  BIGINT         NOT NULL,
    subject_id       BIGINT         NOT NULL,
    coefficient      DECIMAL(4, 2)  NOT NULL,
    active           BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_csa_class FOREIGN KEY (school_class_id) REFERENCES school_class (id),
    CONSTRAINT fk_csa_subject FOREIGN KEY (subject_id) REFERENCES subject (id),
    CONSTRAINT uk_csa_class_subject UNIQUE (school_class_id, subject_id)
);

CREATE TABLE student (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_number  VARCHAR(9)   NOT NULL,
    first_name      VARCHAR(128) NOT NULL,
    last_name       VARCHAR(128) NOT NULL,
    date_of_birth   DATE         NULL,
    gender          VARCHAR(16)  NULL,
    created_at      TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_student_number UNIQUE (student_number)
);

CREATE TABLE student_number_counter (
    start_year  INT PRIMARY KEY,
    next_value  INT NOT NULL
);

CREATE TABLE enrollment (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id        BIGINT       NOT NULL,
    school_class_id   BIGINT       NOT NULL,
    academic_year_id  BIGINT       NOT NULL,
    status            VARCHAR(32)  NOT NULL,
    enrolled_at       TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id) REFERENCES student (id),
    CONSTRAINT fk_enrollment_class FOREIGN KEY (school_class_id) REFERENCES school_class (id),
    CONSTRAINT fk_enrollment_year FOREIGN KEY (academic_year_id) REFERENCES academic_year (id),
    CONSTRAINT uk_enrollment_student_year UNIQUE (student_id, academic_year_id)
);

CREATE INDEX idx_enrollment_year ON enrollment (academic_year_id);
CREATE INDEX idx_enrollment_class ON enrollment (school_class_id);
CREATE INDEX idx_csa_subject ON class_subject_assignment (subject_id);
CREATE INDEX idx_student_names ON student (last_name, first_name);
