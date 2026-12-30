package com.codealpha.gradetracker.view.common;

import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;

/** A table that tints the row under the mouse. */
public final class HoverTable extends JTable {
    private int hoverRow = -1;

    public HoverTable(TableModel model) {
        super(model);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int r = rowAtPoint(e.getPoint());
                if (r != hoverRow) { hoverRow = r; repaint(); }
            }
            @Override public void mouseExited(MouseEvent e) { hoverRow = -1; repaint(); }
        };
        addMouseMotionListener(m);
        addMouseListener(m);
    }

    @Override public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
        Component c = super.prepareRenderer(renderer, row, column);
        if (row == hoverRow && !isRowSelected(row)) c.setBackground(Theme.blend(getBackground(), Theme.accent(), 0.16));
        return c;
    }
}
