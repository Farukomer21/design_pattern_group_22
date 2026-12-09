package com.cafechain.approval;

import com.cafechain.approval.cli.ConsoleMenu;
import com.cafechain.approval.cli.ScenarioRunner;
import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.demo.DemoData;
import com.cafechain.approval.gui.GuiApp;
import com.cafechain.approval.observer.ApproverNotifier;
import com.cafechain.approval.observer.LogObserver;
import com.cafechain.approval.observer.RequesterNotifier;
import com.cafechain.approval.reference.DemoSalaryTable;
import com.cafechain.approval.repository.InMemoryRequestRepository;
import com.cafechain.approval.service.MutableClock;
import com.cafechain.approval.service.WorkflowService;

import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * Starts the application.
 *
 * <pre>
 *   (no arguments)   run the scripted scenarios, then open the interactive menu
 *   --scenarios      only run the scripted scenarios
 *   --menu           only open the interactive menu
 *   --gui            open the Swing window (with mock data)
 * </pre>
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        List<String> flags = Arrays.asList(args);
        if (flags.contains("--gui")) {
            GuiApp.main(args);
            return;
        }
        boolean onlyScenarios = flags.contains("--scenarios");
        boolean onlyMenu = flags.contains("--menu");

        WorkflowService service = createService();

        if (!onlyMenu) {
            new ScenarioRunner(service, System.out).runAll();
        }
        if (!onlyScenarios) {
            new ConsoleMenu(service, new Scanner(System.in), System.out).run();
        }
    }

    /** Wires the backend with the demo organisation, the default policy and the console observers. */
    public static WorkflowService createService() {
        return new WorkflowService(
                DemoData.organization(),
                PolicyConfig.defaults(),
                MutableClock.startingNow(),
                new DemoSalaryTable(),
                new InMemoryRequestRepository(),
                List.of(new LogObserver(System.out::println),
                        new RequesterNotifier(System.out::println),
                        new ApproverNotifier(System.out::println)));
    }
}
