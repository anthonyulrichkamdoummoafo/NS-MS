package com.nsms.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "person_number_counter")
public class PersonNumberCounter {

    @Id
    @Column(name = "start_year")
    private Integer startYear;

    @Column(name = "next_value", nullable = false)
    private int nextValue;

    public Integer getStartYear() { return startYear; }
    public void setStartYear(Integer startYear) { this.startYear = startYear; }
    public int getNextValue() { return nextValue; }
    public void setNextValue(int nextValue) { this.nextValue = nextValue; }
}
