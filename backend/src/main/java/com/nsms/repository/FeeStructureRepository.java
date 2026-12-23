package com.nsms.repository;

import com.nsms.domain.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {
    List<FeeStructure> findByAcademicYearId(Long academicYearId);
    List<FeeStructure> findByAcademicYearIdAndSchoolClassId(Long academicYearId, Long schoolClassId);
    Optional<FeeStructure> findFirstByAcademicYearIdAndFeeCategory_CodeAndGradeLevelId(
            Long academicYearId, String categoryCode, Long gradeLevelId);
    Optional<FeeStructure> findFirstByAcademicYearIdAndFeeCategory_CodeAndSchoolClassId(
            Long academicYearId, String categoryCode, Long schoolClassId);
    Optional<FeeStructure> findFirstByAcademicYearIdAndSchoolClassIdAndFeeCategoryId(
            Long academicYearId, Long schoolClassId, Long feeCategoryId);
}
