package com.cafechain.approval.repository;

import com.cafechain.approval.request.Request;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Keeps requests in memory for the lifetime of the program. */
public final class InMemoryRequestRepository implements RequestRepository {

    private final AtomicLong sequence = new AtomicLong();
    private final Map<Long, Request> requests = new LinkedHashMap<>();

    @Override
    public long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public synchronized void save(Request request) {
        requests.put(request.id(), request);
    }

    @Override
    public synchronized Optional<Request> findById(long id) {
        return Optional.ofNullable(requests.get(id));
    }

    @Override
    public synchronized List<Request> findAll() {
        return List.copyOf(requests.values());
    }
}
