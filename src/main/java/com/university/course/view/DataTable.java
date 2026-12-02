package com.university.course.view;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

final class DataTable<T> extends JTable {
    private final DefaultTableModel model;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final Function<T, Object[]> values;
    private List<T> entries = List.of();

    DataTable(String[] columns, int[] widths, Function<T, Object[]> values) {
        this.values = values;
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        setModel(model);
        sorter = new TableRowSorter<>(model);
        setRowSorter(sorter);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setRowHeight(35);
        setGridColor(Theme.LINE);
        setShowHorizontalLines(true);
        setShowVerticalLines(false);
        setSelectionBackground(new java.awt.Color(0xD9EEF0));
        setSelectionForeground(Theme.INK);
        setForeground(Theme.INK);
        setFillsViewportHeight(true);
        getTableHeader().setReorderingAllowed(false);
        getTableHeader().setPreferredSize(new java.awt.Dimension(1, 34));
        for (int i = 0; i < widths.length; i++) {
            getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    void replace(List<T> rows) {
        clearSelection();
        entries = List.copyOf(rows);
        model.setRowCount(0);
        entries.forEach(row -> model.addRow(values.apply(row)));
    }

    T selected() {
        int index = getSelectedRow();
        return index == -1 ? null : entries.get(convertRowIndexToModel(index));
    }

    void search(String text) {
        String query = text.strip();
        sorter.setRowFilter(query.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(query)));
    }

    JScrollPane scrollPane() {
        var scroll = new JScrollPane(this);
        scroll.getViewport().setBackground(Theme.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        return scroll;
    }
}
