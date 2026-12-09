package com.cafechain.approval.service;

import com.cafechain.approval.approval.ApprovalChainFactory;
import com.cafechain.approval.approval.ApprovalDecision;
import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.domain.Role;
import com.cafechain.approval.exception.NotAuthorizedException;
import com.cafechain.approval.exception.WorkflowException;
import com.cafechain.approval.observer.RequestObserver;
import com.cafechain.approval.processing.CampaignRequestProcessor;
import com.cafechain.approval.processing.FoodRequestProcessor;
import com.cafechain.approval.processing.HiringRequestProcessor;
import com.cafechain.approval.processing.LeaveRequestProcessor;
import com.cafechain.approval.processing.MaintenanceRequestProcessor;
import com.cafechain.approval.processing.MenuItemRequestProcessor;
import com.cafechain.approval.processing.RequestProcessor;
import com.cafechain.approval.processing.SpecialRequestProcessor;
import com.cafechain.approval.processing.TablewareRequestProcessor;
import com.cafechain.approval.quota.SpecialRequestQuota;
import com.cafechain.approval.reference.SalaryReference;
import com.cafechain.approval.repository.RequestRepository;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.FoodRequest;
import com.cafechain.approval.request.HiringRequest;
import com.cafechain.approval.request.LeaveRequest;
import com.cafechain.approval.request.MaintenanceRequest;
import com.cafechain.approval.request.MenuItemRequest;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import com.cafechain.approval.request.SpecialRequest;
import com.cafechain.approval.request.TablewareRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Entry point of the backend. The CLI (and a GUI) only talk to this class.
 *
 * <p>It wires the patterns together: requests (State + Observer subject) are created here,
 * the right {@link RequestProcessor} (Template Method) processes them, and the single approval
 * chain (Chain of Responsibility) routes them.
 */
public final class WorkflowService {

    private final Organization organization;
    private final PolicyConfig config;
    private final MutableClock clock;
    private final RequestRepository repository;
    private final List<RequestObserver> observers;
    private final SpecialRequestQuota quota;
    private final ApprovalHandler approvalChain;
    private final List<RequestProcessor<?>> processors;
    private final ExpirationJob expirationJob;
    private final CampaignRequestProcessor campaignProcessor;

    public WorkflowService(Organization organization, PolicyConfig config, MutableClock clock,
                           SalaryReference salaries, RequestRepository repository, List<RequestObserver> observers) {
        this.organization = Objects.requireNonNull(organization);
        this.config = Objects.requireNonNull(config);
        this.clock = Objects.requireNonNull(clock);
        this.repository = Objects.requireNonNull(repository);
        this.observers = List.copyOf(observers);
        this.quota = new SpecialRequestQuota(repository, config);
        this.approvalChain = ApprovalChainFactory.standardChain(organization);
        this.expirationJob = new ExpirationJob(repository);
        this.campaignProcessor = new CampaignRequestProcessor(config);
        this.processors = List.of(
                new FoodRequestProcessor(config),
                new TablewareRequestProcessor(config, repository),
                new MaintenanceRequestProcessor(config, repository),
                new HiringRequestProcessor(config, salaries),
                new LeaveRequestProcessor(config),
                new MenuItemRequestProcessor(config),
                campaignProcessor,
                new SpecialRequestProcessor(config, quota));
    }

    // ------------------------------------------------------------------
    // Creating drafts (cafe managers only)
    // ------------------------------------------------------------------

    public FoodRequest createFoodRequest(Person requester, String item, int quantity, String unit, BigDecimal amount) {
        requireCafeManager(requester);
        return register(new FoodRequest(repository.nextId(), requester, clock, item, quantity, unit, amount));
    }

    public TablewareRequest createTablewareRequest(Person requester, String item, int quantity, BigDecimal amount) {
        requireCafeManager(requester);
        return register(new TablewareRequest(repository.nextId(), requester, clock, item, quantity, amount));
    }

    public MaintenanceRequest createMaintenanceRequest(Person requester, String equipment, String issue,
                                                       BigDecimal estimatedCost) {
        requireCafeManager(requester);
        return register(new MaintenanceRequest(repository.nextId(), requester, clock, equipment, issue, estimatedCost));
    }

    public HiringRequest createHiringRequest(Person requester, String candidate, String position, int years,
                                             BigDecimal salary, String justification) {
        requireCafeManager(requester);
        return register(new HiringRequest(repository.nextId(), requester, clock, candidate, position, years,
                salary, justification));
    }

    public LeaveRequest createLeaveRequest(Person requester, String employee, LocalDate start, LocalDate end,
                                           String reason) {
        requireCafeManager(requester);
        return register(new LeaveRequest(repository.nextId(), requester, clock, employee, start, end, reason));
    }

    public MenuItemRequest createMenuItemRequest(Person requester, String product, BigDecimal price, String description) {
        requireCafeManager(requester);
        return register(new MenuItemRequest(repository.nextId(), requester, clock, product, price, description));
    }

    public CampaignRequest createCampaignRequest(Person requester, String name, String description,
                                                 LocalDate start, LocalDate end, int discountPercent) {
        requireCafeManager(requester);
        return register(new CampaignRequest(repository.nextId(), requester, clock, name, description, start, end,
                discountPercent));
    }

    /** Fails right away when the requester has no special request rights left this month. */
    public SpecialRequest createSpecialRequest(Person requester, String title, String description,
                                               BigDecimal estimatedAmount) {
        requireCafeManager(requester);
        quota.check(requester, today());
        return register(new SpecialRequest(repository.nextId(), requester, clock, title, description, estimatedAmount));
    }

    private <R extends Request> R register(R request) {
        observers.forEach(request::attach);
        repository.save(request);
        request.announceCreated();
        return request;
    }

    // ------------------------------------------------------------------
    // Lifecycle operations
    // ------------------------------------------------------------------

    /** Runs the request through its processor's template method. */
    public Request submit(long requestId, Person actor) {
        Request request = find(requestId);
        processorFor(request).process(request, actor, approvalChain);
        return request;
    }

    public Request approve(long requestId, Person approver, String note) {
        return decide(requestId, approver, ApprovalDecision.of(note));
    }

    /** Approval of the first step of a special request: the regional manager picks the HQ department. */
    public Request approveAndRoute(long requestId, Person regionalManager, Department department, String note) {
        return decide(requestId, regionalManager, ApprovalDecision.routingTo(department, note));
    }

    private Request decide(long requestId, Person approver, ApprovalDecision decision) {
        Request request = find(requestId);
        request.approve(approver, decision);
        if (request.status() == RequestStatus.APPROVED) {
            processorFor(request).completeApproval(request);
        }
        return request;
    }

    public Request reject(long requestId, Person approver, String reason) {
        Request request = find(requestId);
        request.reject(approver, reason);
        return request;
    }

    public Request cancel(long requestId, Person actor) {
        Request request = find(requestId);
        request.cancel(actor);
        return request;
    }

    /** Expired campaign -> draft, so it can be edited and submitted again. */
    public Request reopen(long requestId, Person actor) {
        Request request = find(requestId);
        request.reopen(actor);
        return request;
    }

    /** Validate a proposed renewal before clearing the previous round or publishing events. */
    public CampaignRequest renewCampaign(long requestId, Person actor, LocalDate start, LocalDate end,
                                         Integer discountPercent, boolean submitNow) {
        CampaignRequest campaign = findCampaign(requestId);
        requireRequester(campaign, actor);
        int discount = discountPercent == null ? campaign.discountPercent() : discountPercent;
        CampaignRequest proposal = new CampaignRequest(requestId, actor, clock, campaign.campaignName(),
                campaign.description(), start, end, discount);
        campaignProcessor.validateRenewal(proposal);
        campaign.reopen(actor);
        campaign.reschedule(start, end);
        if (discount != campaign.discountPercent()) {
            campaign.changeDiscount(discount);
        }
        if (submitNow) {
            submit(requestId, actor);
        }
        return campaign;
    }

    public CampaignRequest rescheduleCampaign(long requestId, Person actor, LocalDate start, LocalDate end) {
        CampaignRequest campaign = findCampaign(requestId);
        requireRequester(campaign, actor);
        campaign.reschedule(start, end);
        return campaign;
    }

    public CampaignRequest changeCampaignDiscount(long requestId, Person actor, int discountPercent) {
        CampaignRequest campaign = findCampaign(requestId);
        requireRequester(campaign, actor);
        campaign.changeDiscount(discountPercent);
        return campaign;
    }

    // ------------------------------------------------------------------
    // Time
    // ------------------------------------------------------------------

    public LocalDate today() {
        return clock.today();
    }

    /** The end-of-day check for today, run on demand (the "button"). */
    public List<Request> runEndOfDayCheck() {
        return expirationJob.run(today());
    }

    /** Moves the clock forward; the end-of-day check runs at the end of every day that passes. */
    public List<Request> advanceDays(int days) {
        if (days < 1) {
            throw new IllegalArgumentException("Advance by at least one day");
        }
        List<Request> expired = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            expired.addAll(runEndOfDayCheck());
            clock.advanceDays(1);
        }
        return expired;
    }

    // ------------------------------------------------------------------
    // Queries ("track request status")
    // ------------------------------------------------------------------

    public Request find(long requestId) {
        return repository.findById(requestId)
                .orElseThrow(() -> new WorkflowException("No request with id #" + requestId));
    }

    public List<Request> allRequests() {
        return repository.findAll();
    }

    public List<Request> requestsOf(Person requester) {
        return repository.findAll().stream().filter(r -> r.requester().equals(requester)).toList();
    }

    /** Requests currently waiting for the given approver. */
    public List<Request> pendingFor(Person approver) {
        return repository.findAll().stream()
                .filter(r -> r.status() == RequestStatus.IN_REVIEW)
                .filter(r -> r.currentApprover().filter(approver::equals).isPresent())
                .toList();
    }

    public int remainingSpecialRequests(Person requester) {
        return quota.remaining(requester, today());
    }

    public LocalDate nextQuotaRenewal() {
        return quota.nextRenewal(today());
    }

    public Organization organization() {
        return organization;
    }

    public PolicyConfig config() {
        return config;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private RequestProcessor<?> processorFor(Request request) {
        return processors.stream()
                .filter(p -> p.supports(request))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No processor for " + request.type()));
    }

    private CampaignRequest findCampaign(long requestId) {
        Request request = find(requestId);
        if (!(request instanceof CampaignRequest campaign)) {
            throw new WorkflowException("Request #" + requestId + " is not a campaign");
        }
        return campaign;
    }

    private static void requireCafeManager(Person person) {
        if (!person.is(Role.CAFE_MANAGER)) {
            throw new NotAuthorizedException("Only cafe managers can open requests (" + person.name()
                    + " is " + person.describe() + ")");
        }
    }

    private static void requireRequester(Request request, Person actor) {
        if (!request.requester().equals(actor)) {
            throw new NotAuthorizedException(actor.name() + " is not the requester of request #" + request.id());
        }
    }
}
