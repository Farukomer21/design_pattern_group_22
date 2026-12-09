package com.cafechain.approval.gui;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestType;
import com.cafechain.approval.service.WorkflowService;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Form to open a new request of any type, as a draft or submitted right away. */
final class NewRequestPanel extends JPanel implements Refreshable {

    /** Creates a draft from the form fields for the given cafe manager. */
    private interface Creator {
        Request create(Person user);
    }

    private static final String DATE_HINT = "Dates: yyyy-mm-dd, today or +N (days from today)";

    private final MainPanel main;
    private final WorkflowService service;
    private final JComboBox<RequestType> typeBox = new JComboBox<>(RequestType.values());
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private final Map<RequestType, Creator> creators = new EnumMap<>(RequestType.class);
    private final JLabel quotaLabel = new JLabel();

    NewRequestPanel(MainPanel main, WorkflowService service, List<String> positions) {
        super(new BorderLayout());
        this.main = main;
        this.service = service;
        buildForms(positions);

        typeBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Object shown = value instanceof RequestType t ? t.label() : value;
                return super.getListCellRendererComponent(list, shown, index, isSelected, cellHasFocus);
            }
        });
        typeBox.addActionListener(e -> cards.show(cardPanel, selectedType().name()));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JLabel typeLabel = new JLabel("Request type:");
        typeLabel.setFont(typeLabel.getFont().deriveFont(Font.BOLD));
        top.add(typeLabel);
        top.add(typeBox);

        JButton saveDraft = new JButton("Save as draft");
        saveDraft.addActionListener(e -> create(false));
        JButton submit = new JButton("Submit");
        submit.setFont(submit.getFont().deriveFont(Font.BOLD));
        submit.addActionListener(e -> create(true));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        buttons.add(submit);
        buttons.add(saveDraft);

        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(cardPanel), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        refresh();
    }

    private RequestType selectedType() {
        return (RequestType) typeBox.getSelectedItem();
    }

    private void create(boolean submitNow) {
        RequestType type = selectedType();
        Person user = main.currentUser();
        main.perform(() -> {
            Request request = creators.get(type).create(user);
            main.showDetails(request);
            if (submitNow) {
                service.submit(request.id(), user);
            }
        });
    }

    private LocalDate date(JTextField field) {
        return Inputs.date(field.getText(), service.today());
    }

    private void buildForms(List<String> positions) {
        Form food = new Form();
        JTextField foodItem = food.text("Item", "coffee beans");
        JTextField foodQty = food.text("Quantity", "20");
        JComboBox<String> foodUnit = food.combo("Unit", "kg", "pcs", "L");
        JTextField foodAmount = food.text("Total amount (TL)", "3000");
        food.note("Rules: max 50 per item, max 100,000 TL. Level by amount: <5,000 SMALL, <25,000 MEDIUM, else LARGE");
        addCard(RequestType.FOOD, food, u -> service.createFoodRequest(u, foodItem.getText(),
                Inputs.integer("Quantity", foodQty.getText()), (String) foodUnit.getSelectedItem(),
                Inputs.money("Amount", foodAmount.getText())));

        Form tableware = new Form();
        JTextField twItem = tableware.text("Item", "latte cups");
        JTextField twQty = tableware.text("Quantity (pieces)", "50");
        JTextField twAmount = tableware.text("Total amount (TL)", "3500");
        tableware.note("Rules: max 200 pieces per cafe per month, max 100,000 TL");
        addCard(RequestType.TABLEWARE, tableware, u -> service.createTablewareRequest(u, twItem.getText(),
                Inputs.integer("Quantity", twQty.getText()), Inputs.money("Amount", twAmount.getText())));

        Form maintenance = new Form();
        JTextField equipment = maintenance.text("Equipment", "espresso machine");
        JTextField issue = maintenance.text("Issue", "steam wand blocked");
        JTextField cost = maintenance.text("Estimated cost (TL)", "2500");
        maintenance.note("Rule: the same equipment only once per month");
        addCard(RequestType.MAINTENANCE, maintenance, u -> service.createMaintenanceRequest(u, equipment.getText(),
                issue.getText(), Inputs.money("Cost", cost.getText())));

        Form hiring = new Form();
        JTextField candidate = hiring.text("Candidate", "Can Er");
        JComboBox<String> position = hiring.combo("Position", positions.toArray(new String[0]));
        JTextField years = hiring.text("Years of experience", "3");
        JTextField salary = hiring.text("Agreed monthly salary (TL)", "36000");
        JTextField reason = hiring.text("Special reason (optional)", "");
        hiring.note("Starts MEDIUM. Salary > 1.5x reference raises the level, > 3x rejects");
        addCard(RequestType.HIRING, hiring, u -> service.createHiringRequest(u, candidate.getText(),
                (String) position.getSelectedItem(), Inputs.integer("Years", years.getText()),
                Inputs.money("Salary", salary.getText()), reason.getText()));

        Form leave = new Form();
        JTextField employee = leave.text("Employee", "Ali Yurt");
        JTextField leaveStart = leave.text("Start date", "+1");
        JTextField leaveEnd = leave.text("End date", "+3");
        JTextField leaveReason = leave.text("Reason", "Annual leave");
        leave.note("No rules. Level by days: up to 2 SMALL, up to 7 MEDIUM, else LARGE. " + DATE_HINT);
        addCard(RequestType.LEAVE, leave, u -> service.createLeaveRequest(u, employee.getText(), date(leaveStart),
                date(leaveEnd), leaveReason.getText()));

        Form menu = new Form();
        JTextField product = menu.text("Product", "Local fig cookie");
        JTextField price = menu.text("Price (TL)", "90");
        JTextField menuDescription = menu.text("Description", "Made with figs from the region");
        menu.note("No rules. Always MEDIUM: regional manager, then HQ Marketing");
        addCard(RequestType.MENU_ITEM, menu, u -> service.createMenuItemRequest(u, product.getText(),
                Inputs.money("Price", price.getText()), menuDescription.getText()));

        Form campaign = new Form();
        JTextField campaignName = campaign.text("Campaign name", "Latte + Cookie combo");
        JTextField campaignDescription = campaign.text("Description", "Afternoon combo");
        JTextField campaignStart = campaign.text("Start date", "today");
        JTextField campaignEnd = campaign.text("End date", "+14");
        JTextField discount = campaign.text("Discount %", "15");
        campaign.note("Max 40% discount. Level: up to 10% SMALL, up to 25% MEDIUM, else LARGE. " + DATE_HINT);
        addCard(RequestType.CAMPAIGN, campaign, u -> service.createCampaignRequest(u, campaignName.getText(),
                campaignDescription.getText(), date(campaignStart), date(campaignEnd),
                Inputs.integer("Discount", discount.getText())));

        Form special = new Form();
        JTextField title = special.text("Title", "Region-specific plates");
        JTextField why = special.text("Why is it special?", "Design for local festival");
        JTextField estimate = special.text("Estimated amount (TL, optional)", "20000");
        special.add("Quota", quotaLabel);
        special.note("No rules, always LARGE. The regional manager chooses the HQ department.");
        addCard(RequestType.SPECIAL, special, u -> service.createSpecialRequest(u, title.getText(), why.getText(),
                Inputs.optionalMoney("Estimate", estimate.getText())));
    }

    private void addCard(RequestType type, Form form, Creator creator) {
        form.finish();
        cardPanel.add(form, type.name());
        creators.put(type, creator);
    }

    @Override
    public void refresh() {
        Person user = main.currentUser();
        if (user != null && user.cafe() != null) {
            quotaLabel.setText(service.remainingSpecialRequests(user) + " of "
                    + service.config().specialRequestMonthlyQuota() + " left this month (renew on "
                    + service.nextQuotaRenewal() + ")");
        }
    }
}
