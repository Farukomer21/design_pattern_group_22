package com.cafechain.approval.rules;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.MaintenanceRequest;
import com.cafechain.approval.request.Request;

import java.time.YearMonth;

/** The same equipment of a cafe can only get one maintenance request per calendar month. */
public final class MaintenanceFrequencyRule extends RuleHandler {

    private final RequestRepository repository;
    private final PolicyConfig config;

    public MaintenanceFrequencyRule(RequestRepository repository, PolicyConfig config) {
        this.repository = repository;
        this.config = config;
    }

    @Override
    protected RuleResult evaluate(Request request) {
        if (!(request instanceof MaintenanceRequest maintenance)) {
            return RuleResult.pass();
        }
        YearMonth month = YearMonth.from(maintenance.submittedOn().orElse(maintenance.today()));
        long sameEquipmentThisMonth = repository.findAll().stream()
                .filter(other -> other instanceof MaintenanceRequest && other.id() != maintenance.id())
                .map(other -> (MaintenanceRequest) other)
                .filter(other -> other.requester().cafe().equals(maintenance.requester().cafe()))
                .filter(other -> other.equipment().trim().equalsIgnoreCase(maintenance.equipment().trim()))
                .filter(other -> other.status().countsAsActive())
                .filter(other -> other.submittedOn().map(YearMonth::from).filter(month::equals).isPresent())
                .count();
        if (sameEquipmentThisMonth >= config.maintenancePerEquipmentPerMonth()) {
            return RuleResult.reject(name(), "'" + maintenance.equipment() + "' of "
                    + maintenance.requester().cafe().name() + " already has " + sameEquipmentThisMonth
                    + " maintenance request(s) this month (limit " + config.maintenancePerEquipmentPerMonth() + ")");
        }
        return RuleResult.pass();
    }
}
