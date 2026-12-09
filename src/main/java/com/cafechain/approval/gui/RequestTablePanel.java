package com.cafechain.approval.gui;

import com.cafechain.approval.request.Request;
import com.cafechain.approval.request.RequestStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A table of requests with a row of action buttons that work on the selected request. */
final class RequestTablePanel extends JPanel implements Refreshable {

    /** A button above the table that acts on the selected request. */
    record RowAction(String label, Consumer<Request> handler) {
    }

    private final Supplier<List<Request>> source;
    private final RequestTableModel model = new RequestTableModel();
    private final JTable table = new JTable(model);

    RequestTablePanel(String hint, Supplier<List<Request>> source, Consumer<Request> onSelect, List<RowAction> actions) {
        super(new BorderLayout());
        this.source = source;

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths = {40, 95, 85, 70, 95, 95, 290};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(RequestTableModel.STATUS_COLUMN).setCellRenderer(new StatusRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selected().ifPresent(onSelect);
            }
        });

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (RowAction action : actions) {
            JButton button = new JButton(action.label());
            button.addActionListener(e -> selected().ifPresentOrElse(action.handler(),
                    () -> JOptionPane.showMessageDialog(this, "Select a request in the table first.")));
            bar.add(button);
        }
        JLabel hintLabel = new JLabel(hint);
        hintLabel.setForeground(Color.GRAY);
        bar.add(hintLabel);

        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        add(bar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    Optional<Request> selected() {
        int row = table.getSelectedRow();
        return row < 0 ? Optional.empty() : Optional.of(model.at(row));
    }

    int rowCount() {
        return model.getRowCount();
    }

    @Override
    public void refresh() {
        long keep = selected().map(Request::id).orElse(-1L);
        model.setRows(source.get());
        int row = model.indexOf(keep);
        if (row >= 0) {
            table.setRowSelectionInterval(row, row);
        }
    }

    /** Colours the status cell. */
    private static final class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setFont(c.getFont().deriveFont(Font.BOLD));
            if (!isSelected && value instanceof RequestStatus status) {
                c.setForeground(colorOf(status));
            }
            return c;
        }

        private static Color colorOf(RequestStatus status) {
            return switch (status) {
                case DRAFT -> new Color(110, 110, 110);
                case SUBMITTED, IN_REVIEW -> new Color(30, 90, 190);
                case APPROVED -> new Color(20, 130, 60);
                case REJECTED -> new Color(190, 40, 40);
                case CANCELLED -> new Color(120, 120, 120);
                case EXPIRED -> new Color(200, 120, 0);
            };
        }
    }
}
