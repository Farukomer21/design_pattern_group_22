package com.cafechain.approval.gui;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.util.function.Supplier;

/** Inbox of the current user, filled by {@link NotificationCenter} (an observer). */
final class NotificationsPanel extends JPanel implements Refreshable {

    private final DefaultListModel<NotificationCenter.Notification> model = new DefaultListModel<>();
    private final Supplier<java.util.List<NotificationCenter.Notification>> source;

    NotificationsPanel(Supplier<java.util.List<NotificationCenter.Notification>> source) {
        super(new BorderLayout());
        this.source = source;
        JList<NotificationCenter.Notification> list = new JList<>(model);
        list.setFixedCellHeight(26);
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        add(new JScrollPane(list), BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        model.clear();
        source.get().forEach(model::addElement);
    }
}
