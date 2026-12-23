package com.nsms.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "teaching_assignment")
public class TeachingAssignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "teacher_id")
    private Teacher teacher;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "school_class_id")
    private SchoolClass schoolClass;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "subject_id")
    private Subject subject;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "academic_year_id")
    private AcademicYear academicYear;
    @Column(nullable = false) private boolean active = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Teacher getTeacher() { return teacher; }
    public void setTeacher(Teacher teacher) { this.teacher = teacher; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public void setSchoolClass(SchoolClass schoolClass) { this.schoolClass = schoolClass; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
