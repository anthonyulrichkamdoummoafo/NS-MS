package com.nsms.service;

import com.nsms.domain.PersonNumberCounter;
import com.nsms.repository.PersonNumberCounterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PersonNumberGenerator {

    private final PersonNumberCounterRepository counterRepository;

    public PersonNumberGenerator(PersonNumberCounterRepository counterRepository) {
        this.counterRepository = counterRepository;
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
