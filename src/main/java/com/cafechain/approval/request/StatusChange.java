package com.cafechain.approval.request;

import com.cafechain.approval.domain.Person;

import java.time.LocalDate;

/** One line of a request's status history ("track request status"). */
public record StatusChange(LocalDate date, RequestStatus from, RequestStatus to, Person actor, String message) {

    @Override
    public String toString() {
        String transition = from == null ? String.valueOf(to) : from + " -> " + to;
        String who = actor == null ? "system" : actor.name();
        return date + "  " + transition + "  (" + who + ")  " + message;
    }
}
