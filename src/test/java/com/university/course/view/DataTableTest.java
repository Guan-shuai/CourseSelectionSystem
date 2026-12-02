package com.university.course.view;

import org.junit.Test;
import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class DataTableTest {
    @Test
    public void sortingAndFilteringKeepActionsBoundToTheDisplayedRow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var table = new DataTable<String>(new String[]{"Code"}, new int[]{100}, code -> new Object[]{code});
            table.replace(List.of("CS102", "CS101", "CS105"));
            table.getRowSorter().toggleSortOrder(0);
            table.setRowSelectionInterval(0, 0);
            assertEquals("CS101", table.selected());
            table.search("105");
            table.setRowSelectionInterval(0, 0);
            assertEquals("CS105", table.selected());
        });
    }
}
