package com.cafechain.approval.gui;

import com.cafechain.approval.domain.Person;
import com.cafechain.approval.request.Request;

import javax.swing.table.AbstractTableModel;
import java.util.List;

/** Table model listing requests. */
final class RequestTableModel extends AbstractTableModel {

    static final int STATUS_COLUMN = 2;

    private static final String[] COLUMNS = {"ID", "Type", "Status", "Level", "Requester", "Waiting for", "Summary"};

    private List<Request> rows = List.of();

    void setRows(List<Request> newRows) {
        rows = List.copyOf(newRows);
        fireTableDataChanged();
    }

    Request at(int row) {
        return rows.get(row);
    }

    int indexOf(long requestId) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).id() == requestId) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Request r = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> "#" + r.id();
            case 1 -> r.type().label();
            case 2 -> r.status();
            case 3 -> r.level() == null ? "-" : r.level();
            case 4 -> r.requester().name();
            case 5 -> r.currentApprover().map(Person::name).orElse("-");
            case 6 -> r.summary();
            default -> "";
        };
    }
}
