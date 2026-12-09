package com.cafechain.approval.processing;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.MaintenanceRequest;
import com.cafechain.approval.rules.MaintenanceFrequencyRule;
import com.cafechain.approval.rules.RuleHandler;

import java.util.List;

/** Template Method - concrete class for repair and overhaul requests. */
public final class MaintenanceRequestProcessor extends AmountBasedProcessor<MaintenanceRequest> {

    private final RequestRepository repository;

    public MaintenanceRequestProcessor(PolicyConfig config, RequestRepository repository) {
        super(MaintenanceRequest.class, config);
        this.repository = repository;
    }

    @Override
    protected void validateDetails(MaintenanceRequest request) {
        require(hasText(request.equipment()), "Equipment is required");
        require(hasText(request.issue()), "Describe the issue");
    }

    @Override
    protected List<RuleHandler> specificRules(MaintenanceRequest request) {
        return List.of(new MaintenanceFrequencyRule(repository, config));
    }
}
