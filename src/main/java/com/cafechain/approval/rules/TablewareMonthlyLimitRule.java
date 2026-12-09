package com.cafechain.approval.rules;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.TablewareRequest;

import java.time.YearMonth;

/** A cafe cannot request more than 200 tableware pieces in one calendar month. */
public final class TablewareMonthlyLimitRule extends RuleHandler {

    private final RequestRepository repository;
    private final PolicyConfig config;

    public TablewareMonthlyLimitRule(RequestRepository repository, PolicyConfig config) {
        this.repository = repository;
        this.config = config;
    }

    @Override
    protected RuleResult evaluate(Request request) {
        if (!(request instanceof TablewareRequest tableware)) {
            return RuleResult.pass();
        }
        YearMonth month = YearMonth.from(tableware.submittedOn().orElse(tableware.today()));
        long alreadyRequested = repository.findAll().stream()
                .filter(other -> other instanceof TablewareRequest && other.id() != tableware.id())
                .filter(other -> other.requester().cafe().equals(tableware.requester().cafe()))
                .filter(other -> other.status().countsAsActive())
                .filter(other -> other.submittedOn().map(YearMonth::from).filter(month::equals).isPresent())
                .mapToLong(other -> ((TablewareRequest) other).quantity())
                .sum();
        long total = alreadyRequested + tableware.quantity();
        if (total > config.tablewareMonthlyLimitPerCafe()) {
            return RuleResult.reject(name(), tableware.requester().cafe().name() + " already requested "
                    + alreadyRequested + " pieces this month; " + tableware.quantity() + " more would exceed the monthly limit of "
                    + config.tablewareMonthlyLimitPerCafe());
        }
        return RuleResult.pass();
    }
}
