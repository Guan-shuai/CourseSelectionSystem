package com.university.course.view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Font;
import java.awt.LayoutManager;

final class Theme {
    static final Color PAGE = new Color(0xF3F6FA);
    static final Color WHITE = Color.WHITE;
    static final Color INK = new Color(0x142B43);
    static final Color MUTED = new Color(0x45617C);
    static final Color ACCENT = new Color(0x0A6171);
    static final Color LINE = new Color(0xCEDAE5);
    static final Color ERROR = new Color(0xA2212B);
    static final Color SUCCESS = new Color(0x17654A);

    private Theme() {
    }

    static JPanel panel(LayoutManager layout, Color background) {
        var panel = new JPanel(layout);
        panel.setBackground(background);
        return panel;
    }

    static JLabel label(String text, int size, int style, Color color) {
        var label = new JLabel(text);
        label.setFont(new Font("Dialog", style, size));
        label.setForeground(color);
        return label;
    }

    static JButton button(String text, boolean primary) {
        var button = new JButton(text);
        button.setFont(new Font("Dialog", Font.BOLD, 13));
        button.setForeground(primary ? WHITE : INK);
        button.setBackground(primary ? ACCENT : WHITE);
        button.setMargin(new java.awt.Insets(8, 15, 8, 15));
        return button;
    }

    static Border padding(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }
}
