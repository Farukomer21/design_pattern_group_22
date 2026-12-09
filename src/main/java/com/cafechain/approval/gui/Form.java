package com.cafechain.approval.gui;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Small helper to build label / field forms. */
final class Form extends JPanel {

    private int row;

    Form() {
        super(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    JTextField text(String label, String value) {
        JTextField field = new JTextField(value, 26);
        add(label, field);
        return field;
    }

    @SafeVarargs
    final <T> JComboBox<T> combo(String label, T... items) {
        JComboBox<T> box = new JComboBox<>(items);
        add(label, box);
        return box;
    }

    void add(String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.insets = new Insets(4, 4, 4, 8);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        add(field, c);
    }

    void note(String text) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.gridx = 0;
        c.gridwidth = 2;
        c.insets = new Insets(8, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        JLabel label = new JLabel(text);
        label.setForeground(java.awt.Color.GRAY);
        add(label, c);
    }

    /** Pushes the rows to the top. */
    void finish() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.weighty = 1;
        add(new JPanel(), c);
    }
}
