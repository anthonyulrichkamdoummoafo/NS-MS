package com.nsms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "student_charge")
public class StudentCharge {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "student_id")
    private Student student;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "academic_year_id")
    private AcademicYear academicYear;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "fee_category_id")
    private FeeCategory feeCategory;
    @Column(nullable = false) private String label;
    @Column(name = "amount_due", nullable = false, precision = 12, scale = 2) private BigDecimal amountDue;
    @Column(nullable = false, length = 8) private String currency = "XAF";
    @Column(name = "created_at", nullable = false) private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }
    public FeeCategory getFeeCategory() { return feeCategory; }
    public void setFeeCategory(FeeCategory feeCategory) { this.feeCategory = feeCategory; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public BigDecimal getAmountDue() { return amountDue; }
    public void setAmountDue(BigDecimal amountDue) { this.amountDue = amountDue; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
