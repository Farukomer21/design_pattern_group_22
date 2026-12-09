package com.cafechain.approval.quota;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.QuotaExceededException;
import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Monthly quota of special requests per cafe manager (3 by default).
 *
 * <p>A right is used the moment a special request is submitted, whatever its result (approved,
 * rejected, still waiting or cancelled later). Rights renew on the 1st of every month.
 */
public final class SpecialRequestQuota {

    private final RequestRepository repository;
    private final PolicyConfig config;

    public SpecialRequestQuota(RequestRepository repository, PolicyConfig config) {
        this.repository = Objects.requireNonNull(repository);
        this.config = Objects.requireNonNull(config);
    }

    public int used(Person requester, LocalDate today) {
        YearMonth month = YearMonth.from(today);
        return (int) repository.findAll().stream()
                .filter(r -> r.type() == RequestType.SPECIAL && r.requester().equals(requester))
                .map(Request::submittedOn)
                .filter(date -> date.map(YearMonth::from).filter(month::equals).isPresent())
                .count();
    }

    public int remaining(Person requester, LocalDate today) {
        return Math.max(0, config.specialRequestMonthlyQuota() - used(requester, today));
    }

    /** First day of next month, when the rights are renewed. */
    public LocalDate nextRenewal(LocalDate today) {
        return YearMonth.from(today).plusMonths(1).atDay(1);
    }

    /** Throws if the requester has no rights left this month. */
    public void check(Person requester, LocalDate today) {
        if (remaining(requester, today) == 0) {
            LocalDate renewal = nextRenewal(today);
            throw new QuotaExceededException(requester.name() + " has used all "
                    + config.specialRequestMonthlyQuota() + " special requests of this month. Rights renew on "
                    + renewal + ".", renewal);
        }
    }
}
