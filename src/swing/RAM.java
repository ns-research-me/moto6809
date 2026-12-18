package swing;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

/**
 * Vue memoire RAM (0x0000 - 0x03FF), branchee directement sur la memoire
 * du simulateur.
 */
public class RAM extends JFrame {

    private static final long serialVersionUID = 1L;
    private final Simulator sim;
    private final MemoryModel model;

    public RAM(Simulator sim) {
        this.sim = sim;
        setAlwaysOnTop(true);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setBounds(550, 120, 212, 276);
        model = new MemoryModel(sim, Simulator.RAM_BASE, Simulator.RAM_SIZE);
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(false);
        getContentPane().setLayout(new BorderLayout(0, 0));
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        applyLanguage();
    }

    /** Met a jour le titre, les entetes de colonnes et l'orientation. */
    public void applyLanguage() {
        setTitle(L.t("menu.ram"));
        applyComponentOrientation(L.orientation());
        model.fireTableStructureChanged();
        revalidate();
        repaint();
    }

    public void refresh() {
        model.fireTableDataChanged();
    }

    /** Modele de table generique pour une fenetre memoire. */
    static class MemoryModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final Simulator sim;
        private final int base;
        private final int size;

        MemoryModel(Simulator sim, int base, int size) {
            this.sim = sim;
            this.base = base;
            this.size = size;
        }

        @Override
        public int getRowCount() {
            return size;
        }

        @Override
        public int getColumnCount() {
            return 2;
        }

        @Override
        public String getColumnName(int column) {
            return column == 0 ? L.t("mem.address") : L.t("mem.data");
        }

        @Override
        public Object getValueAt(int row, int column) {
            if (column == 0) {
                return String.format("%04X", base + row);
            }
            return String.format("%02X", sim.read8(base + row));
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }
}
