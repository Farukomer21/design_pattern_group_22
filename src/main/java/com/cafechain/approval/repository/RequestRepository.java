package com.cafechain.approval.repository;

import com.cafechain.approval.request.Request;

import java.util.List;
import java.util.Optional;

/** Storage of requests. The project uses an in-memory implementation; a database could be plugged in behind this interface. */
public interface RequestRepository {

    long nextId();

    void save(Request request);

    Optional<Request> findById(long id);

    /** All requests in creation order. */
    List<Request> findAll();
}
