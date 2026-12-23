package com.nsms.repository;

import com.nsms.domain.ParentGuardian;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ParentGuardianRepository extends JpaRepository<ParentGuardian, Long> {
    List<ParentGuardian> findAllByOrderByLastNameAscFirstNameAsc();
    Optional<ParentGuardian> findByEmailIgnoreCase(String email);
    Optional<ParentGuardian> findByParentNumber(String parentNumber);
}
