ALTER TABLE school_class
    ADD COLUMN homeroom_teacher_id BIGINT NULL;

ALTER TABLE school_class
    ADD CONSTRAINT fk_school_class_homeroom_teacher
        FOREIGN KEY (homeroom_teacher_id) REFERENCES teacher (id);
