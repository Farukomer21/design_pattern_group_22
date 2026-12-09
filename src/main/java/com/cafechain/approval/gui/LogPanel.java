package com.cafechain.approval.gui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Font;

/** Bottom panel that shows, live, what the console observers write (LOG / NOTIFY lines). */
final class LogPanel extends JPanel {

    private final JTextArea area = new JTextArea();

    LogPanel() {
        super(new BorderLayout());
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setMargin(new java.awt.Insets(4, 6, 4, 6));

        JLabel title = new JLabel("Live log - written by the observers (LogObserver, RequesterNotifier, ApproverNotifier)");
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> area.setText(""));

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        header.add(title, BorderLayout.WEST);
        header.add(clear, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);
        add(new JScrollPane(area), BorderLayout.CENTER);
    }

    /** Safe to call from any thread. */
    void append(String line) {
        Runnable task = () -> {
            area.append(line + "\n");
            area.setCaretPosition(area.getDocument().getLength());
        };
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }
}
