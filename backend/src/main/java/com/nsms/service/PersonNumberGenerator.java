package com.nsms.service;

import com.nsms.domain.PersonNumberCounter;
import com.nsms.repository.PersonNumberCounterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PersonNumberGenerator {

    private final PersonNumberCounterRepository counterRepository;

    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public PersonNumberGenerator(PersonNumberCounterRepository counterRepository,
                                 org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.counterRepository = counterRepository;
    }

    /** Pupil ID: school-wide sequence for the year, class level, year. 01N026, then 02P126, and so on. */
    @Transactional
    public String allocatePupil(String gradeCode, int startYear) {
        String level = levelCode(gradeCode);
        String counter = "AL"; // one sequence shared by the whole school
        jdbc.update("INSERT IGNORE INTO pupil_id_counter (level_code, start_year, next_value) VALUES (?, ?, 1)",
                counter, startYear);
        int value = jdbc.queryForObject(
                "SELECT next_value FROM pupil_id_counter WHERE level_code = ? AND start_year = ? FOR UPDATE",
                Integer.class, counter, startYear);
        jdbc.update("UPDATE pupil_id_counter SET next_value = ? WHERE level_code = ? AND start_year = ?",
                value + 1, counter, startYear);
        return String.format("%02d%s%02d", value, level, startYear % 100);
    }

    private static String levelCode(String gradeCode) {
        if (gradeCode.equals("PRE")) return "N0";
        if (gradeCode.matches("NUR[12]")) return "N" + gradeCode.substring(3);
        if (gradeCode.matches("CL[1-6]")) return "P" + gradeCode.substring(2);
        throw new IllegalStateException("No pupil ID code for class level " + gradeCode);
    }

    @Transactional
    public String allocate(int startYear) {
        counterRepository.insertIfAbsent(startYear);
        PersonNumberCounter counter = counterRepository.findByStartYearForUpdate(startYear)
                .orElseThrow(() -> new IllegalStateException("Unable to initialize person number counter for " + startYear));
        int value = counter.getNextValue();
        counter.setNextValue(value + 1);
        counterRepository.saveAndFlush(counter);
        return String.format("%d-%04d", startYear, value);
    }
}
