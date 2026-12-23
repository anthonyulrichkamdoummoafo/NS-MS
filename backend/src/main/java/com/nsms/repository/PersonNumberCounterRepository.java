package com.nsms.repository;

import com.nsms.domain.PersonNumberCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PersonNumberCounterRepository extends JpaRepository<PersonNumberCounter, Integer> {

    @Query(value = "SELECT * FROM person_number_counter WHERE start_year = :startYear FOR UPDATE", nativeQuery = true)
    Optional<PersonNumberCounter> findByStartYearForUpdate(@Param("startYear") Integer startYear);

    @Modifying
    @Query(value = "INSERT IGNORE INTO person_number_counter (start_year, next_value) VALUES (:startYear, 1)", nativeQuery = true)
    int insertIfAbsent(@Param("startYear") Integer startYear);
}
