package com.nsms.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "fee_structure")
public class FeeStructure {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "fee_category_id")
    private FeeCategory feeCategory;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "academic_year_id")
    private AcademicYear academicYear;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "grade_level_id")
    private GradeLevel gradeLevel;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "school_class_id")
    private SchoolClass schoolClass;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(nullable = false, length = 8) private String currency = "XAF";
    @Column(nullable = false) private String label;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public FeeCategory getFeeCategory() { return feeCategory; }
    public void setFeeCategory(FeeCategory feeCategory) { this.feeCategory = feeCategory; }
    public AcademicYear getAcademicYear() { return academicYear; }
    public void setAcademicYear(AcademicYear academicYear) { this.academicYear = academicYear; }
    public GradeLevel getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(GradeLevel gradeLevel) { this.gradeLevel = gradeLevel; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public void setSchoolClass(SchoolClass schoolClass) { this.schoolClass = schoolClass; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
}
