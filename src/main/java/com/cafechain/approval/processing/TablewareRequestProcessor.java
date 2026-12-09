package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.TablewareRequest;
import com.cafechain.approval.rules.RuleHandler;
import com.cafechain.approval.rules.TablewareMonthlyLimitRule;

import java.util.List;

/** Template Method - concrete class for tableware. */
public final class TablewareRequestProcessor extends AmountBasedProcessor<TablewareRequest> {

    private final RequestRepository repository;

    public TablewareRequestProcessor(PolicyConfig config, RequestRepository repository) {
        super(TablewareRequest.class, config);
        this.repository = repository;
    }

    @Override
    protected void validateDetails(TablewareRequest request) {
        require(hasText(request.itemName()), "Item name is required");
        require(request.quantity() > 0, "Quantity must be positive");
    }

    @Override
    protected List<RuleHandler> specificRules(TablewareRequest request) {
        return List.of(new TablewareMonthlyLimitRule(repository, config));
    }
}
