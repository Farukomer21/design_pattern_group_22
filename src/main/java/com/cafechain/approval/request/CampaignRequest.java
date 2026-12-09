package com.cafechain.approval.request;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;

import java.time.Clock;
import java.time.LocalDate;

/**
 * A local campaign (combo products included). Every campaign has a start and an end date, even a
 * "permanent" one. After the end date an approved campaign expires and has to be edited and sent again.
 */
public final class CampaignRequest extends Request {

    private final String campaignName;
    private final String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private int discountPercent;

    public CampaignRequest(long id, Person requester, Clock clock, String campaignName, String description,
                           LocalDate startDate, LocalDate endDate, int discountPercent) {
        super(id, RequestType.CAMPAIGN, requester, clock);
        this.campaignName = campaignName;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
        this.discountPercent = discountPercent;
    }

    /** Changes the dates. Only allowed while the campaign is a draft. */
    public void reschedule(LocalDate newStart, LocalDate newEnd) {
        requireEditable();
        this.startDate = newStart;
        this.endDate = newEnd;
        note("Rescheduled: " + newStart + " to " + newEnd);
    }

    /** Changes the discount. Only allowed while the campaign is a draft. */
    public void changeDiscount(int newDiscountPercent) {
        requireEditable();
        this.discountPercent = newDiscountPercent;
        note("Discount changed to " + newDiscountPercent + "%");
    }

    public String campaignName() {
        return campaignName;
    }

    public String description() {
        return description;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public int discountPercent() {
        return discountPercent;
    }

    @Override
    public Department department() {
        return Department.MARKETING;
    }

    @Override
    public String summary() {
        return "'" + campaignName + "' " + discountPercent + "% off, " + startDate + " to " + endDate;
    }
}
