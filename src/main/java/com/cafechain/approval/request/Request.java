package com.cafechain.approval.request;

import com.cafechain.approval.approval.ApprovalDecision;
import com.cafechain.approval.approval.ApprovalHandler;
import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Level;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.exception.IllegalTransitionException;
import com.cafechain.approval.observer.EventType;
import com.cafechain.approval.observer.RequestEvent;
import com.cafechain.approval.observer.RequestObserver;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Base class of every request in the workflow.
 *
 * <p>It plays two pattern roles:
 * <ul>
 *   <li><b>State - Context:</b> it holds its current {@link RequestState} and delegates every
 *       lifecycle operation (submit, approve, reject, cancel, expire, reopen) to it.
 *       The request itself never checks "if status == ..."; the state object decides.</li>
 *   <li><b>Observer - Subject:</b> it keeps a list of {@link RequestObserver}s and notifies them
 *       about every change (status, level, assignment, notes).</li>
 * </ul>
 * Subclasses add the fields of each request type.
 */
public abstract class Request {

    private final long id;
    private final RequestType type;
    private final Person requester;
    private final Clock clock;
    private final LocalDate createdOn;

    private RequestState state = new DraftState();
    private Level level;
    private final List<String> levelUpReasons = new ArrayList<>();
    private ApprovalHandler currentStep;
    private LocalDate submittedOn;
    private String closingReason;

    private final List<StatusChange> history = new ArrayList<>();
    private final List<ApprovalRecord> approvals = new ArrayList<>();
    private final List<RequestObserver> observers = new ArrayList<>();

    protected Request(long id, RequestType type, Person requester, Clock clock) {
        this.id = id;
        this.type = Objects.requireNonNull(type, "type");
        this.requester = Objects.requireNonNull(requester, "requester");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.createdOn = LocalDate.now(clock);
        history.add(new StatusChange(createdOn, null, RequestStatus.DRAFT, requester, "Created as draft"));
    }

    // ------------------------------------------------------------------
    // Observer pattern - Subject role
    // ------------------------------------------------------------------

    public void attach(RequestObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void detach(RequestObserver observer) {
        observers.remove(observer);
    }

    private void notifyObservers(RequestEvent event) {
        for (RequestObserver observer : List.copyOf(observers)) {
            observer.onEvent(event);
        }
    }

    /** Publishes an event that does not change the status (level raised, assignment, note...). */
    void publish(EventType eventType, Person actor, Person assignee, String message) {
        notifyObservers(new RequestEvent(this, eventType, status(), status(), actor, assignee, message, today()));
    }

    /** Announces the creation of this draft to the observers. Called once, after observers are attached. */
    public void announceCreated() {
        notifyObservers(new RequestEvent(this, EventType.CREATED, null, RequestStatus.DRAFT,
                requester, null, summary(), today()));
    }

    /** Publishes an informational note about this request. */
    public void note(String message) {
        publish(EventType.NOTE, null, null, message);
    }

    // ------------------------------------------------------------------
    // State pattern - Context role: every operation is delegated to the current state
    // ------------------------------------------------------------------

    public void submit(Person actor) {
        state.submit(this, actor);
    }

    public void autoReject(String ruleName, String message) {
        state.autoReject(this, ruleName, message);
    }

    public void startReview(ApprovalHandler approvalChain) {
        state.startReview(this, approvalChain);
    }

    public void approve(Person approver, ApprovalDecision decision) {
        state.approve(this, approver, decision);
    }

    public void reject(Person approver, String reason) {
        state.reject(this, approver, reason);
    }

    public void cancel(Person actor) {
        state.cancel(this, actor);
    }

    public void expire() {
        state.expire(this);
    }

    public void reopen(Person actor) {
        state.reopen(this, actor);
    }

    /** Called by the state objects only: switches state, records history and notifies observers. */
    void changeState(RequestState next, Person actor, String message) {
        RequestStatus from = state.status();
        state = next;
        history.add(new StatusChange(today(), from, next.status(), actor, message));
        notifyObservers(new RequestEvent(this, EventType.STATUS_CHANGED, from, next.status(),
                actor, null, message, today()));
    }

    /** Called by the state objects only: sets the approval step currently waiting for a decision. */
    void assign(ApprovalHandler step) {
        currentStep = step;
        if (step != null) {
            publish(EventType.ASSIGNED, null, step.approverFor(this), "Waiting for " + step.stepName());
        }
    }

    /** Called by the state objects only: remembers an approved step and its note. */
    void recordApproval(Person approver, String step, String note) {
        approvals.add(new ApprovalRecord(today(), approver, step, note));
    }

    void setSubmittedOn(LocalDate date) {
        submittedOn = date;
    }

    void setClosingReason(String reason) {
        closingReason = reason;
    }

    ApprovalHandler currentStepHandler() {
        return currentStep;
    }

    /** Clears everything decided in the previous round before a request is edited and sent again. */
    void resetForResubmission() {
        level = null;
        levelUpReasons.clear();
        currentStep = null;
        submittedOn = null;
        closingReason = null;
        approvals.clear();
    }

    /** Field setters of subclasses call this: a request can only be edited as a draft. */
    protected final void requireEditable() {
        if (!state.isEditable()) {
            throw new IllegalTransitionException("Request #" + id
                    + " can only be edited as a draft (current status: " + status() + ")");
        }
    }

    // ------------------------------------------------------------------
    // Approval level
    // ------------------------------------------------------------------

    /** Sets the starting level while the request is being submitted (Template Method step). */
    public void assignInitialLevel(Level initial) {
        if (status() != RequestStatus.SUBMITTED) {
            throw new IllegalTransitionException("The level of request #" + id
                    + " can only be set while it is being submitted");
        }
        level = Objects.requireNonNull(initial, "initial level");
        levelUpReasons.clear();
    }

    /**
     * Raises the level by one step, up to the LARGE ceiling. Any rule of the rule chain may call this.
     *
     * @return true if the level changed, false if it was already at the ceiling
     */
    public boolean raiseLevel(String reason) {
        if (level == null) {
            throw new IllegalStateException("Level of request #" + id + " has not been assigned yet");
        }
        if (level.isMax()) {
            note("Level already " + level + ", not raised further (" + reason + ")");
            return false;
        }
        Level old = level;
        level = level.next();
        levelUpReasons.add(reason);
        publish(EventType.LEVEL_RAISED, null, null, old + " -> " + level + " (" + reason + ")");
        return true;
    }

    // ------------------------------------------------------------------
    // Type specific information (implemented by subclasses)
    // ------------------------------------------------------------------

    /** The HQ department whose category manager reviews this request. */
    public abstract Department department();

    /** The money amount that decides the level, if the type has one. */
    public Optional<BigDecimal> amount() {
        return Optional.empty();
    }

    /** One-line human readable description of the request. */
    public abstract String summary();

    // ------------------------------------------------------------------
    // Getters
    // ------------------------------------------------------------------

    public long id() {
        return id;
    }

    public RequestType type() {
        return type;
    }

    public Person requester() {
        return requester;
    }

    public LocalDate createdOn() {
        return createdOn;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public RequestStatus status() {
        return state.status();
    }

    public RequestState state() {
        return state;
    }

    /** Null until the request is submitted. */
    public Level level() {
        return level;
    }

    public List<String> levelUpReasons() {
        return Collections.unmodifiableList(levelUpReasons);
    }

    /** The person the request is currently waiting for, if it is in review. */
    public Optional<Person> currentApprover() {
        return currentStep == null ? Optional.empty() : Optional.of(currentStep.approverFor(this));
    }

    /** Name of the approval step currently waiting, if any. */
    public Optional<String> currentStepName() {
        return currentStep == null ? Optional.empty() : Optional.of(currentStep.stepName());
    }

    public Optional<LocalDate> submittedOn() {
        return Optional.ofNullable(submittedOn);
    }

    /** Why the request was rejected, if it was. */
    public Optional<String> closingReason() {
        return Optional.ofNullable(closingReason);
    }

    /** Steps approved so far in the current round, oldest first. */
    public List<ApprovalRecord> approvals() {
        return Collections.unmodifiableList(approvals);
    }

    /** The notes written by earlier approvers, e.g. {@code Selin Kara: "ok"; Ece Tan: "urgent"}; empty if none. */
    public String approvalNotesSummary() {
        StringBuilder text = new StringBuilder();
        for (ApprovalRecord record : approvals) {
            if (record.hasNote()) {
                if (text.length() > 0) {
                    text.append("; ");
                }
                text.append(record.approver().name()).append(": \"").append(record.note()).append('"');
            }
        }
        return text.toString();
    }

    public List<StatusChange> history() {
        return Collections.unmodifiableList(history);
    }

    @Override
    public String toString() {
        return "#" + id + " " + type.label() + " [" + status() + "] " + summary();
    }
}
