INSERT INTO grade_level (code, name, sort_order) VALUES
    ('NUR1', 'Nursery 1', 1),
    ('NUR2', 'Nursery 2', 2),
    ('CL1',  'Class 1',   3),
    ('CL2',  'Class 2',   4),
    ('CL3',  'Class 3',   5),
    ('CL4',  'Class 4',   6),
    ('CL5',  'Class 5',   7),
    ('CL6',  'Class 6',   8);

INSERT INTO academic_year (code, start_year, end_year, label, start_date, end_date, active)
VALUES ('2026-2027', 2026, 2027, 'Academic Year 2026-2027', '2026-09-01', '2027-06-30', TRUE);

INSERT INTO school_class (name, academic_year_id, grade_level_id, capacity)
SELECT gl.name, ay.id, gl.id, NULL
FROM academic_year ay
CROSS JOIN grade_level gl
WHERE ay.code = '2026-2027'
ORDER BY gl.sort_order;
