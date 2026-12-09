package com.cafechain.approval.gui;

import com.cafechain.approval.cli.RequestPrinter;
import com.cafechain.approval.request.Request;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Font;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Right panel: details and full status history of the selected request ("track request status"). */
final class RequestDetailPanel extends JPanel implements Refreshable {

    private final JTextArea area = new JTextArea();
    private Request current;

    RequestDetailPanel() {
        super(new BorderLayout());
        JLabel title = new JLabel("Request details and history");
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        title.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setMargin(new java.awt.Insets(6, 6, 6, 6));
        add(title, BorderLayout.NORTH);
        add(new JScrollPane(area), BorderLayout.CENTER);
        clear();
    }

    void show(Request request) {
        current = request;
        refresh();
    }

    void clear() {
        current = null;
        area.setText("\n  Select a request to see its details.");
        area.setCaretPosition(0);
    }

    @Override
    public void refresh() {
        if (current == null) {
            return;
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream stream = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new RequestPrinter(stream).details(current);
        area.setText(buffer.toString(StandardCharsets.UTF_8));
        area.setCaretPosition(0);
    }
}
