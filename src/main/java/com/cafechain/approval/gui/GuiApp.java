package com.cafechain.approval.gui;

import com.cafechain.approval.config.PolicyConfig;
import com.cafechain.approval.demo.DemoData;
import com.cafechain.approval.demo.MockDataSeeder;
import com.cafechain.approval.observer.ApproverNotifier;
import com.cafechain.approval.observer.LogObserver;
import com.cafechain.approval.observer.RequesterNotifier;
import com.cafechain.approval.reference.DemoSalaryTable;
import com.cafechain.approval.repository.InMemoryRequestRepository;
import com.cafechain.approval.service.MutableClock;
import com.cafechain.approval.service.WorkflowService;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.util.List;

/**
 * Swing front end for the presentation. It wires the same backend as the console application,
 * adds a GUI observer ({@link NotificationCenter}) and loads mock data.
 */
public final class GuiApp {

    private GuiApp() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GuiApp::start);
    }

    private static void start() {
        useNimbusLookAndFeel();

        LogPanel log = new LogPanel();
        NotificationCenter notifications = new NotificationCenter();
        DemoSalaryTable salaries = new DemoSalaryTable();

        WorkflowService service = new WorkflowService(
                DemoData.organization(),
                PolicyConfig.defaults(),
                MutableClock.startingNow(),
                salaries,
                new InMemoryRequestRepository(),
                List.of(new LogObserver(log::append),
                        new RequesterNotifier(log::append),
                        new ApproverNotifier(log::append),
                        notifications));

        log.append("=== Loading mock data ===");
        MockDataSeeder.seed(service);
        log.append("=== Mock data loaded. Pick a person in the left menu to act as them. ===");

        MainPanel mainPanel = new MainPanel(service, notifications, log, List.copyOf(salaries.positions()));

        JFrame frame = new JFrame("Cafe Chain - Approval Workflow");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(mainPanel);
        frame.setMinimumSize(new Dimension(1100, 700));
        frame.setSize(1360, 860);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        SwingUtilities.invokeLater(mainPanel::placeDividers);
    }

    private static void useNimbusLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // keep the default look and feel
        }
    }
}
