package com.cafechain.approval.service;

import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * End-of-day check: every approved campaign whose end date is today or earlier expires.
 * Campaigns still waiting for approval are left alone; once approved, the next check expires them.
 */
public final class ExpirationJob {

    private final RequestRepository repository;

    public ExpirationJob(RequestRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    /** Runs the check for the given day and returns the campaigns that expired. */
    public List<Request> run(LocalDate endOfDay) {
        List<Request> expired = new ArrayList<>();
        for (Request request : repository.findAll()) {
            if (request instanceof CampaignRequest campaign
                    && campaign.status() == RequestStatus.APPROVED
                    && !campaign.endDate().isAfter(endOfDay)) {
                campaign.expire();
                expired.add(campaign);
            }
        }
        return expired;
    }
}
