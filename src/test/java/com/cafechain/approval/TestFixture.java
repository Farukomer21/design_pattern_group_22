package com.cafechain.approval;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.demo.DemoData;
import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.observer.RequestEvent;
import com.cafechain.approval.reference.DemoSalaryTable;
import com.cafechain.approval.repository.InMemoryRequestRepository;
import com.cafechain.approval.service.MutableClock;
import com.cafechain.approval.service.WorkflowService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Builds a fresh service on a fixed date, with an observer that records every event. */
public final class TestFixture {

    public static final LocalDate START = LocalDate.of(2026, 12, 7);

    public final MutableClock clock = MutableClock.startingAt(START);
    public final Organization org = DemoData.organization();
    public final List<RequestEvent> events = new ArrayList<>();
    public final WorkflowService service = new WorkflowService(org, PolicyConfig.defaults(), clock,
            new DemoSalaryTable(), new InMemoryRequestRepository(), List.of(events::add));

    public final Person elif = person("elif");
    public final Person deniz = person("deniz");
    public final Person mert = person("mert");
    public final Person selin = person("selin");
    public final Person kerem = person("kerem");
    public final Person ece = person("ece");
    public final Person burak = person("burak");
    public final Person nil = person("nil");
    public final Person ada = person("ada");
    public final Person okan = person("okan");

    public Person person(String id) {
        return org.findPerson(id).orElseThrow();
    }

    public static BigDecimal tl(String amount) {
        return new BigDecimal(amount);
    }
}
