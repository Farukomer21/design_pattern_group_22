package com.cafechain.approval.gui;

import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Person;
import com.cafechain.approval.domain.Role;
import com.cafechain.approval.exception.WorkflowException;
import com.cafechain.approval.request.CampaignRequest;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;
import com.cafechain.approval.request.SpecialRequest;
import com.cafechain.approval.service.WorkflowService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Root panel of the GUI. The window always acts as one person (chosen in the left menu);
 * the tabs in the middle change with that person's role.
 *
 * <p>The GUI only calls {@link WorkflowService}; all business logic stays in the backend.
 */
final class MainPanel extends JPanel {

    private final WorkflowService service;
    private final NotificationCenter notifications;
    private final LogPanel log;
    private final List<String> positions;

    private final UserSidebar sidebar;
    private final RequestDetailPanel details = new RequestDetailPanel();
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel userTitle = new JLabel();
    private final JSplitPane upper;
    private final JLabel userSubtitle = new JLabel();
    private final List<Refreshable> tabContents = new ArrayList<>();

    private Person currentUser;
    private NotificationsPanel notificationsPanel;
    private RequestTablePanel inbox;
    private boolean rebuildingTabs;

    MainPanel(WorkflowService service, NotificationCenter notifications, LogPanel log, List<String> positions) {
        super(new BorderLayout());
        this.service = service;
        this.notifications = notifications;
        this.log = log;
        this.positions = positions;
        this.sidebar = new UserSidebar(this, service, notifications);

        userTitle.setFont(userTitle.getFont().deriveFont(Font.BOLD, 17f));
        userSubtitle.setForeground(Color.GRAY);
        JPanel userHeader = new JPanel(new BorderLayout());
        userHeader.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
        userHeader.add(userTitle, BorderLayout.NORTH);
        userHeader.add(userSubtitle, BorderLayout.SOUTH);

        tabs.addChangeListener(e -> onTabChanged());

        JPanel work = new JPanel(new BorderLayout());
        work.add(userHeader, BorderLayout.NORTH);
        work.add(tabs, BorderLayout.CENTER);

        upper = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, work, details);
        details.setPreferredSize(new java.awt.Dimension(440, 0));
        upper.setResizeWeight(0.62);
        upper.setBorder(null);
        JSplitPane vertical = new JSplitPane(JSplitPane.VERTICAL_SPLIT, upper, log);
        vertical.setResizeWeight(0.70);
        vertical.setBorder(null);

        add(sidebar, BorderLayout.WEST);
        add(vertical, BorderLayout.CENTER);

        switchUser(service.organization().peopleWithRole(Role.CAFE_MANAGER).get(0));
    }

    /** Gives the details panel about a third of the width; call once the window is visible. */
    void placeDividers() {
        upper.setDividerLocation(0.66);
    }

    Person currentUser() {
        return currentUser;
    }

    // ------------------------------------------------------------------
    // Switching user and building the role specific tabs
    // ------------------------------------------------------------------

    void switchUser(Person person) {
        currentUser = person;
        sidebar.select(person);
        userTitle.setText(person.name());
        userSubtitle.setText(person.describe() + (person.is(Role.CAFE_MANAGER)
                ? "  -  opens requests for the cafe"
                : "  -  approves requests waiting in the inbox"));
        details.clear();
        rebuildTabs();
        refresh();
    }

    private void rebuildTabs() {
        rebuildingTabs = true;
        tabs.removeAll();
        tabContents.clear();
        inbox = null;

        if (currentUser.is(Role.CAFE_MANAGER)) {
            addTab("My requests", new RequestTablePanel("Track the status of your requests",
                    () -> service.requestsOf(currentUser), details::show, List.of(
                    new RequestTablePanel.RowAction("Submit draft", r -> perform(() -> service.submit(r.id(), currentUser))),
                    new RequestTablePanel.RowAction("Cancel", r -> perform(() -> service.cancel(r.id(), currentUser))),
                    new RequestTablePanel.RowAction("Reopen expired campaign", this::reopenCampaign))));
            addTab("New request", new NewRequestPanel(this, service, positions));
        } else {
            inbox = new RequestTablePanel("Requests waiting for your decision",
                    () -> service.pendingFor(currentUser), details::show, List.of(
                    new RequestTablePanel.RowAction("Approve", this::approve),
                    new RequestTablePanel.RowAction("Reject", this::reject)));
            addTab("Waiting for me", inbox);
        }
        notificationsPanel = new NotificationsPanel(() -> notifications.of(currentUser));
        addTab("Notifications", notificationsPanel);
        addTab("All requests", new RequestTablePanel("Every request in the system (read only)",
                service::allRequests, details::show, List.of()));
        rebuildingTabs = false;
        tabs.setSelectedIndex(0);
    }

    private void addTab(String title, JComponent content) {
        tabs.addTab(title, content);
        tabContents.add((Refreshable) content);
    }

    private void onTabChanged() {
        if (!rebuildingTabs && tabs.getSelectedComponent() == notificationsPanel) {
            notifications.markRead(currentUser);
            updateTabTitles();
            sidebar.refresh();
        }
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    /** Runs a backend action; business errors are shown to the user and logged, then everything is redrawn. */
    void perform(Runnable action) {
        try {
            action.run();
        } catch (WorkflowException | IllegalArgumentException | IllegalStateException | DateTimeParseException e) {
            log.append("BLOCKED " + e.getMessage());
            JOptionPane.showMessageDialog(this, e.getMessage(), "Not allowed", JOptionPane.WARNING_MESSAGE);
        }
        refresh();
    }

    void showDetails(Request request) {
        details.show(request);
    }

    void advanceDays(int days) {
        perform(() -> {
            List<Request> expired = service.advanceDays(days);
            log.append("CLOCK   business date is now " + service.today() + " (" + expired.size()
                    + " campaign(s) expired on the way)");
        });
    }

    void runEndOfDayCheck() {
        perform(() -> {
            List<Request> expired = service.runEndOfDayCheck();
            log.append("CLOCK   end-of-day check for " + service.today() + ": " + expired.size() + " campaign(s) expired");
        });
    }

    private void approve(Request request) {
        String earlierNotes = request.approvalNotesSummary();
        String notesLine = earlierNotes.isEmpty() ? "No notes from earlier steps." : "Notes from earlier steps: " + earlierNotes;
        boolean needsRouting = request instanceof SpecialRequest special && !special.isRouted()
                && currentUser.is(Role.REGIONAL_MANAGER);
        if (needsRouting) {
            JComboBox<Department> department = new JComboBox<>(Department.values());
            department.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                              boolean isSelected, boolean cellHasFocus) {
                    Object shown = value instanceof Department d ? d.label() : value;
                    return super.getListCellRendererComponent(list, shown, index, isSelected, cellHasFocus);
                }
            });
            JTextField note = new JTextField();
            Object[] message = {notesLine, " ", "Special request: which HQ department should continue the review?",
                    department, "Note for the next approvers (optional):", note};
            int answer = JOptionPane.showConfirmDialog(this, message, "Approve and route #" + request.id(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (answer == JOptionPane.OK_OPTION) {
                perform(() -> service.approveAndRoute(request.id(), currentUser,
                        (Department) department.getSelectedItem(), note.getText()));
            }
        } else {
            String note = JOptionPane.showInputDialog(this, new Object[]{notesLine, " ",
                    "Note for the next approvers (optional):"}, "Approve #" + request.id(), JOptionPane.QUESTION_MESSAGE);
            if (note != null) {
                perform(() -> service.approve(request.id(), currentUser, note));
            }
        }
        details.show(request);
    }

    private void reject(Request request) {
        String reason = JOptionPane.showInputDialog(this, "Reason for rejecting #" + request.id() + ":",
                "Reject", JOptionPane.WARNING_MESSAGE);
        if (reason != null) {
            perform(() -> service.reject(request.id(), currentUser, reason));
            details.show(request);
        }
    }

    private void reopenCampaign(Request request) {
        if (!(request instanceof CampaignRequest campaign) || campaign.status() != RequestStatus.EXPIRED) {
            JOptionPane.showMessageDialog(this, "Select an EXPIRED campaign.");
            return;
        }
        JTextField start = new JTextField("today");
        JTextField end = new JTextField("+30");
        JTextField discount = new JTextField(String.valueOf(campaign.discountPercent()));
        Object[] message = {"New start date (yyyy-mm-dd, today, +N):", start, "New end date:", end,
                "Discount %:", discount};
        int answer = JOptionPane.showConfirmDialog(this, message, "Reopen campaign #" + request.id(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        perform(() -> service.renewCampaign(campaign.id(), currentUser,
                Inputs.date(start.getText(), service.today()), Inputs.date(end.getText(), service.today()),
                Inputs.integer("Discount", discount.getText()), true));
        details.show(request);
    }

    // ------------------------------------------------------------------
    // Redraw
    // ------------------------------------------------------------------

    void refresh() {
        tabContents.forEach(Refreshable::refresh);
        if (tabs.getSelectedComponent() == notificationsPanel && currentUser != null) {
            notifications.markRead(currentUser);
        }
        updateTabTitles();
        details.refresh();
        sidebar.refresh();
    }

    private void updateTabTitles() {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            Component c = tabs.getComponentAt(i);
            if (c == notificationsPanel) {
                int unread = notifications.unread(currentUser);
                tabs.setTitleAt(i, unread == 0 ? "Notifications" : "Notifications (" + unread + ")");
            } else if (c == inbox) {
                tabs.setTitleAt(i, "Waiting for me (" + inbox.rowCount() + ")");
            }
        }
    }
}
