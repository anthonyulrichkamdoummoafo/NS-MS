CREATE TABLE pupil_id_counter (
    level_code CHAR(2) NOT NULL,
    start_year INT NOT NULL,
    next_value INT NOT NULL,
    PRIMARY KEY (level_code, start_year)
);

INSERT INTO grade_level (code, name, sort_order) VALUES ('PRE', 'Pre-Nursery', 0);

INSERT INTO school_class (name, academic_year_id, grade_level_id, capacity)
SELECT gl.name, ay.id, gl.id, NULL
FROM academic_year ay
CROSS JOIN grade_level gl
WHERE gl.code = 'PRE';
