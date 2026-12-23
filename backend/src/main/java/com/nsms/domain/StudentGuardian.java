package com.nsms.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "student_guardian")
public class StudentGuardian {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "student_id")
    private Student student;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "parent_id")
    private ParentGuardian parent;
    private String relationship;
    @Column(name = "primary_contact", nullable = false) private boolean primaryContact;
    @Column(name = "financially_responsible", nullable = false) private boolean financiallyResponsible = true;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public ParentGuardian getParent() { return parent; }
    public void setParent(ParentGuardian parent) { this.parent = parent; }
    public String getRelationship() { return relationship; }
    public void setRelationship(String relationship) { this.relationship = relationship; }
    public boolean isPrimaryContact() { return primaryContact; }
    public void setPrimaryContact(boolean primaryContact) { this.primaryContact = primaryContact; }
    public boolean isFinanciallyResponsible() { return financiallyResponsible; }
    public void setFinanciallyResponsible(boolean financiallyResponsible) { this.financiallyResponsible = financiallyResponsible; }
}
