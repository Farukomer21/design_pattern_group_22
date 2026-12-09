# Cafe Chain Approval Workflow

CSE351 Design Patterns term project, option 9 (Approval Workflow System).

**Project team:** Ömer Faruk Aydön, Yusuf Fidan and Umutcan Özkan.

The cafe managers of a cafe chain open requests: food and tableware purchases, maintenance, hiring,
staff leave, local menu items, campaigns and "special" requests. Submission validates every request and applies the automatic rules for its type.
Requests that pass go to 1 to 3 human approvers. How many depends on the request's type and amount.
Everyone involved is notified, and every step is logged so the status of any request can be tracked.

## Submission documents

The [design report (PDF)](docs/Design-Report.pdf) contains the project overview, functional policies,
pattern mapping, alternatives and trade-offs, all five UML diagrams, verification and AI tool disclosure.

| UML diagram | View |
|---|---|
| Overall class structure | [SVG](docs/uml/01-system.svg) |
| Chain of Responsibility | [SVG](docs/uml/02-chain.svg) |
| State | [SVG](docs/uml/03-state.svg) |
| Observer | [SVG](docs/uml/04-observer.svg) |
| Template Method | [SVG](docs/uml/05-template.svg) |

## Design patterns

| Pattern | Problem it solves | Participants (role -> class) |
|---|---|---|
| **Chain of Responsibility** (rule chain) | Reject invalid requests automatically, one independent rule at a time; the first broken rule stops the chain with its own message. A rule may also raise the approval level. | Handler -> `RuleHandler` · ConcreteHandlers -> `MaxAmountRule`, `FoodQuantityRule`, `TablewareMonthlyLimitRule`, `MaintenanceFrequencyRule`, `SalaryRule`, `CampaignDateRule`, `CampaignDiscountRule` · Client -> `RequestProcessor` |
| **Chain of Responsibility** (approval chain) | Route a request to the right approvers depending on its level, without the request knowing who they are. | Handler -> `ApprovalHandler` · ConcreteHandlers -> `RegionalManagerHandler`, `CategoryManagerHandler`, `DirectorHandler` · Client -> `SubmittedState`, `InReviewState` |
| **State** | Track the request status and allow only the operations that make sense in each status. | Context -> `Request` · State -> `RequestState` (`AbstractRequestState`) · ConcreteStates -> `DraftState`, `SubmittedState`, `InReviewState`, `ApprovedState`, `RejectedState`, `CancelledState`, `ExpiredState` |
| **Observer** | Notify stakeholders and keep an audit log whenever a request changes. | Subject -> `Request` · Observer -> `RequestObserver` · ConcreteObservers -> `LogObserver`, `RequesterNotifier`, `ApproverNotifier` |
| **Template Method** | Process every request type with the same fixed steps; only the type specific steps differ. | AbstractClass -> `RequestProcessor` (template method `process`), `AmountBasedProcessor` · ConcreteClasses -> `FoodRequestProcessor`, `TablewareRequestProcessor`, `MaintenanceRequestProcessor`, `HiringRequestProcessor`, `LeaveRequestProcessor`, `MenuItemRequestProcessor`, `CampaignRequestProcessor`, `SpecialRequestProcessor` |

### How a request flows

1. A cafe manager creates a **draft** (`WorkflowService.createXxxRequest`).
2. `submit` runs the **template method** `RequestProcessor.process`:
   validate -> (quota check) -> Draft to Submitted -> initial level -> **rule chain** -> start review.
3. The **approval chain** picks the first approver. Each approval passes the request to the next handler that has to review it.
4. Every change goes through the **State** objects and is published to the **observers**.

### Approval levels

| Level | Approvers |
|---|---|
| SMALL | regional manager |
| MEDIUM | regional manager -> HQ manager of the request's department |
| LARGE | regional manager -> HQ department manager -> HQ operations director |

| Request type | Rule chain | Starting level |
|---|---|---|
| Food, Tableware, Maintenance | yes | by amount: under 5,000 TL SMALL, under 25,000 TL MEDIUM, otherwise LARGE |
| Hiring | yes (salary) | MEDIUM; salary over 1.5x the reference raises it, over 3x rejects |
| Leave | no | by days: up to 2 SMALL, up to 7 MEDIUM, otherwise LARGE |
| Menu item | no | MEDIUM |
| Campaign (combos too) | yes | by discount: up to 10% SMALL, up to 25% MEDIUM, otherwise LARGE |
| Special | no (monthly quota of 3) | always LARGE; the regional manager chooses the HQ department |

The 100,000 TL cap applies to food, tableware and maintenance purchases. A special request can include
a larger estimate and always goes through all three human approvers. The regional-only SMALL route lets
a region authorize routine work locally. Higher levels bring the responsible HQ department and, on the
LARGE route, the director into the decision. Workflow thresholds are defined in `config/PolicyConfig.java`.

## Requirements

- JDK 17 or newer
- Maven 3.8+ (optional; you can also compile with `javac`, see below)

## Build and run

The submission ZIP includes the executable JAR. After extracting the ZIP, open a terminal in
`Cafe-Chain-Approval-Workflow` and run the graphical demonstration with Java 17 or later:

```bash
java -jar target/cafe-approval-workflow.jar --gui
```

To rebuild from source with Maven:

```bash
mvn package                       # compiles, runs the unit tests, builds the jar
java -jar target/cafe-approval-workflow.jar
```

Without Maven (Linux / macOS):

```bash
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
java -cp out com.cafechain.approval.App
```

Without Maven (Windows, cmd):

```bat
dir /s /b src\main\java\*.java > sources.txt
javac -d out @sources.txt
java -cp out com.cafechain.approval.App
```

### Run modes

| Command | What happens |
|---|---|
| `java -jar target/cafe-approval-workflow.jar` | Runs the scripted scenarios, then opens the interactive menu |
| `... --scenarios` | Only the scripted scenarios |
| `... --menu` | Only the interactive menu |
| `... --gui` | Opens the Swing window, preloaded with mock data |

The **scripted scenarios** show each pattern in action, one scenario at a time. The output contains:

- `LOG` lines - written by `LogObserver` for every change
- `NOTIFY` lines - simulated notifications from `RequesterNotifier` and `ApproverNotifier`
- `>>` lines - what the scenario is about to do
- `BLOCKED` lines - operations the system refused, as expected

The **interactive menu** lets you play any person of the demo company, create requests with your own
parameters, approve, reject or cancel them, and move the clock forward. Moving the clock forward is how
you see campaigns expire and monthly limits reset; it uses an application clock, so the computer's
clock is never touched.

Money fields accept `125.50` or `125,50`, and grouped amounts such as `12,345.50` or `12.345,50`.
A single separator followed by three digits is a thousands separator, as in `5,000` or `5.000`.

Dates can be entered as `yyyy-mm-dd`, `today` or `+N` (N days from today).

### Graphical interface (for the presentation)

```bash
java -jar target/cafe-approval-workflow.jar --gui
# or, without Maven:
java -cp out com.cafechain.approval.gui.GuiApp
```

The window opens with mock data already in the repository (`demo/MockDataSeeder`): requests waiting in
several inboxes, approved and rejected ones, a draft and a campaign that expires after two days.

- **Left menu:** the business date with `+1 day`, `+7 days` and `Run end-of-day check`, and every
  person of the company. Click a person to act as them: submit a request as a cafe manager, then click
  the regional manager and approve it right away. Badges show how many requests wait for each approver
  and how many unread notifications each cafe manager has.
- **Middle:** tabs that depend on the role. Cafe managers get *My requests* and *New request*;
  approvers get *Waiting for me*. Everyone gets *Notifications* and *All requests*.
- **Right:** details and the full status history of the selected request.
- **Bottom:** the live log written by the observers.

The GUI only calls `WorkflowService`; it adds one more observer, `gui/NotificationCenter`, which fills
each person's notification inbox.

## Demo company

| Person | Role |
|---|---|
| Elif Kaya | Cafe manager, Lara (Mediterranean) |
| Deniz Arslan | Cafe manager, Konyaalti (Mediterranean) |
| Mert Aksoy | Cafe manager, Alsancak (Aegean) |
| Selin Kara | Regional manager, Mediterranean |
| Kerem Bal | Regional manager, Aegean |
| Ece Tan / Burak Demir / Can Polat / Nil Akman / Ada Yaman | HQ managers: Food / Tableware / Maintenance / Human Resources / Marketing |
| Okan Aras | HQ operations director |

Positions known by the demo salary table: barista, cashier, cook, shift supervisor.

## Tests

```bash
mvn test
```

The tests (JUnit 5, `src/test/java`) cover the state transitions, both chains, the template method
steps and hooks, the observers, the special request quota and campaign expiry. Regression tests also exercise exact salary
thresholds, amount parsing, approval details, purchase limits and retries after an invalid campaign renewal.

## Project structure

```
src/main/java/com/cafechain/approval/
  App.java              entry point
  approval/             Chain of Responsibility - approval chain
  rules/                Chain of Responsibility - automatic rejection rules
  request/              Request types (State context, Observer subject) and the State classes
  observer/             Observer interface and concrete observers
  processing/           Template Method - request processors
  service/              WorkflowService (backend entry point), application clock, end-of-day job
  quota/                monthly special request quota
  repository/           in-memory request storage
  reference/            salary reference lookup (demo table)
  config/               business policy numbers
  domain/               organisation, people, levels, departments
  cli/                  scripted scenarios and interactive menu
  gui/                  Swing interface (presentation only)
  demo/                 demo company and mock data
src/test/java/...       unit tests
```

The backend does not depend on any user interface: the CLI and the GUI only call `WorkflowService`.
