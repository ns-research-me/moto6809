package swing;

import java.awt.BorderLayout;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;

/**
 * Vue memoire ROM (0x1400 - 0x17FF), branchee directement sur la memoire
 * du simulateur. Le code assemble y apparait des le chargement du programme.
 */
public class ROM extends JFrame {

    private static final long serialVersionUID = 1L;
    private final Simulator sim;
    private final RAM.MemoryModel model;

    public ROM(Simulator sim) {
        this.sim = sim;
        setAlwaysOnTop(true);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setBounds(750, 120, 212, 276);
        model = new RAM.MemoryModel(sim, Simulator.ROM_BASE, Simulator.ROM_SIZE);
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(false);
        getContentPane().setLayout(new BorderLayout(0, 0));
        getContentPane().add(new JScrollPane(table), BorderLayout.CENTER);
        applyLanguage();
    }

    /** Met a jour le titre, les entetes de colonnes et l'orientation. */
    public void applyLanguage() {
        setTitle(L.t("menu.rom"));
        applyComponentOrientation(L.orientation());
        model.fireTableStructureChanged();
        revalidate();
        repaint();
    }

    public void refresh() {
        model.fireTableDataChanged();
    }
}
