package com.cafechain.approval.gui;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.domain.Role;
import com.cafechain.approval.service.WorkflowService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Left menu: the business date with clock buttons, and the list of people to switch between.
 * Clicking a person makes the whole window act as that person.
 */
final class UserSidebar extends JPanel implements Refreshable {

    private static final int SIDEBAR_WIDTH = 280;
    private static final Color SIDEBAR_BG = new Color(36, 41, 51);
    private static final Color SELECTED_BG = new Color(64, 110, 190);
    private static final Color MUTED = new Color(165, 172, 185);
    private static final Color BADGE = new Color(220, 120, 30);

    private final MainPanel main;
    private final WorkflowService service;
    private final NotificationCenter notifications;
    private final DefaultListModel<Person> people = new DefaultListModel<>();
    private final JList<Person> list = new JList<>(people);
    private final JLabel dateLabel = new JLabel();
    private boolean updatingSelection;

    UserSidebar(MainPanel main, WorkflowService service, NotificationCenter notifications) {
        super(new BorderLayout());
        this.main = main;
        this.service = service;
        this.notifications = notifications;
        setBackground(SIDEBAR_BG);
        setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));

        service.organization().people().forEach(people::addElement);
        list.setBackground(SIDEBAR_BG);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new PersonRenderer());
        list.setFixedCellWidth(SIDEBAR_WIDTH - 16);
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingSelection && list.getSelectedValue() != null) {
                main.switchUser(list.getSelectedValue());
            }
        });

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(SIDEBAR_BG);

        add(header(), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel header() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBackground(SIDEBAR_BG);
        header.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 14));

        JLabel title = new JLabel("Cafe Chain");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(Color.WHITE);
        JLabel subtitle = new JLabel("Approval workflow");
        subtitle.setForeground(MUTED);
        dateLabel.setForeground(Color.WHITE);
        dateLabel.setFont(dateLabel.getFont().deriveFont(Font.BOLD));

        JButton plusOne = new JButton("+1 day");
        plusOne.setToolTipText("Move the business date forward; the end-of-day check runs for the day that ends");
        plusOne.addActionListener(e -> main.advanceDays(1));
        JButton plusSeven = new JButton("+7 days");
        plusSeven.addActionListener(e -> main.advanceDays(7));
        JButton endOfDay = new JButton("Run end-of-day check");
        endOfDay.setToolTipText("Expire approved campaigns whose end date is today or earlier");
        endOfDay.addActionListener(e -> main.runEndOfDayCheck());

        JPanel clockButtons = new JPanel(new GridLayout(1, 2, 6, 0));
        clockButtons.setOpaque(false);
        clockButtons.add(plusOne);
        clockButtons.add(plusSeven);
        clockButtons.setAlignmentX(LEFT_ALIGNMENT);
        clockButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        endOfDay.setAlignmentX(LEFT_ALIGNMENT);
        endOfDay.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        JLabel switchLabel = new JLabel("SWITCH USER");
        switchLabel.setForeground(MUTED);
        switchLabel.setFont(switchLabel.getFont().deriveFont(Font.BOLD, 11f));

        header.add(title);
        header.add(subtitle);
        header.add(Box.createVerticalStrut(14));
        header.add(dateLabel);
        header.add(Box.createVerticalStrut(6));
        header.add(clockButtons);
        header.add(Box.createVerticalStrut(6));
        header.add(endOfDay);
        header.add(Box.createVerticalStrut(16));
        header.add(switchLabel);
        return header;
    }

    /** Highlights the given person without triggering another switch. */
    void select(Person person) {
        updatingSelection = true;
        list.setSelectedValue(person, true);
        updatingSelection = false;
    }

    @Override
    public void refresh() {
        dateLabel.setText("Business date: " + service.today());
        list.repaint();
    }

    private String badgeFor(Person person) {
        if (person.is(Role.CAFE_MANAGER)) {
            int unread = notifications.unread(person);
            return unread == 0 ? "" : unread + " new";
        }
        int waiting = service.pendingFor(person).size();
        return waiting == 0 ? "" : waiting + " waiting";
    }

    private static String groupTitle(Role role) {
        return switch (role) {
            case CAFE_MANAGER -> "CAFE MANAGERS";
            case REGIONAL_MANAGER -> "REGIONAL MANAGERS";
            case CATEGORY_MANAGER -> "HQ DEPARTMENT MANAGERS";
            case DIRECTOR -> "HQ DIRECTOR";
        };
    }

    /** Two-line cell (name, position) with a group header above the first person of each role. */
    private final class PersonRenderer implements ListCellRenderer<Person> {
        @Override
        public Component getListCellRendererComponent(JList<? extends Person> jList, Person person, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JPanel cell = new JPanel(new BorderLayout());
            cell.setBackground(SIDEBAR_BG);

            boolean firstOfGroup = index == 0 || jList.getModel().getElementAt(index - 1).role() != person.role();
            if (firstOfGroup) {
                JLabel group = new JLabel(groupTitle(person.role()));
                group.setForeground(MUTED);
                group.setFont(group.getFont().deriveFont(Font.BOLD, 10.5f));
                group.setBorder(BorderFactory.createEmptyBorder(10, 14, 4, 14));
                cell.add(group, BorderLayout.NORTH);
            }

            JPanel body = new JPanel(new BorderLayout(6, 0));
            body.setBackground(isSelected ? SELECTED_BG : SIDEBAR_BG);
            body.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 10));

            JPanel text = new JPanel(new GridLayout(2, 1));
            text.setOpaque(false);
            JLabel name = new JLabel(person.name());
            name.setForeground(Color.WHITE);
            name.setFont(name.getFont().deriveFont(Font.BOLD));
            JLabel position = new JLabel(person.describe());
            position.setForeground(isSelected ? Color.WHITE : MUTED);
            position.setFont(position.getFont().deriveFont(11f));
            text.add(name);
            text.add(position);
            body.add(text, BorderLayout.CENTER);

            String badge = badgeFor(person);
            if (!badge.isEmpty()) {
                JLabel badgeLabel = new JLabel(badge);
                badgeLabel.setOpaque(true);
                badgeLabel.setBackground(BADGE);
                badgeLabel.setForeground(Color.WHITE);
                badgeLabel.setFont(badgeLabel.getFont().deriveFont(Font.BOLD, 10.5f));
                badgeLabel.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
                JPanel badgeWrap = new JPanel(new java.awt.GridBagLayout());
                badgeWrap.setOpaque(false);
                badgeWrap.add(badgeLabel);
                body.add(badgeWrap, BorderLayout.EAST);
            }
            cell.add(body, BorderLayout.CENTER);
            return cell;
        }
    }
}
