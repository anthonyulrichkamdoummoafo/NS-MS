package com.nsms.repository;

import com.nsms.domain.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeacherRepository extends JpaRepository<Teacher, Long> {
    List<Teacher> findAllByOrderByLastNameAscFirstNameAsc();
}
