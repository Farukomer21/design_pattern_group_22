package com.cafechain.approval.domain;

import com.cafechain.approval.exception.WorkflowException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The cafe chain's structure: cafes and the people who work in the approval workflow. */
public final class Organization {

    private final Map<String, Cafe> cafes = new LinkedHashMap<>();
    private final Map<String, Person> people = new LinkedHashMap<>();

    public Organization addCafe(Cafe cafe) {
        cafes.put(cafe.id(), cafe);
        return this;
    }

    public Organization addPerson(Person person) {
        people.put(person.id(), person);
        return this;
    }

    public List<Cafe> cafes() {
        return List.copyOf(cafes.values());
    }

    public List<Person> people() {
        return List.copyOf(people.values());
    }

    public Optional<Person> findPerson(String id) {
        return Optional.ofNullable(people.get(id));
    }

    public List<Person> peopleWithRole(Role role) {
        List<Person> result = new ArrayList<>();
        for (Person p : people.values()) {
            if (p.is(role)) {
                result.add(p);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public Person regionalManagerOf(String region) {
        return people.values().stream()
                .filter(p -> p.is(Role.REGIONAL_MANAGER) && p.region().equals(region))
                .findFirst()
                .orElseThrow(() -> new WorkflowException("No regional manager for region " + region));
    }

    public Person categoryManagerOf(Department department) {
        return people.values().stream()
                .filter(p -> p.is(Role.CATEGORY_MANAGER) && p.department() == department)
                .findFirst()
                .orElseThrow(() -> new WorkflowException("No HQ manager for department " + department.label()));
    }

    public Person director() {
        return people.values().stream()
                .filter(p -> p.is(Role.DIRECTOR))
                .findFirst()
                .orElseThrow(() -> new WorkflowException("No operations director defined"));
    }
}
