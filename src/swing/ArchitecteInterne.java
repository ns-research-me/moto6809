package swing;

import java.awt.Color;
import java.awt.Font;
import java.net.URL;

import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Fenetre "Architecture interne du 6809" : affiche l'etat des registres
 * et des drapeaux du processeur.
 */
public class ArchitecteInterne extends JFrame {

    private static final long serialVersionUID = 1L;

    private final JLabel pc = new JLabel("1400");
    private final JLabel instruPc = new JLabel("");
    private final JLabel s = new JLabel("0000");
    private final JLabel u = new JLabel("0000");
    private final JLabel a = new JLabel("00");
    private final JLabel b = new JLabel("00");
    private final JLabel dp = new JLabel("00");
    private final JLabel x = new JLabel("0000");
    private final JLabel y = new JLabel("0000");
    private final JLabel e = new JLabel("0");
    private final JLabel f = new JLabel("0");
    private final JLabel h = new JLabel("0");
    private final JLabel i = new JLabel("0");
    private final JLabel n = new JLabel("0");
    private final JLabel z = new JLabel("1");
    private final JLabel v = new JLabel("0");
    private final JLabel c = new JLabel("0");

    public ArchitecteInterne() {
        setResizable(false);
        setAlwaysOnTop(true);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setBounds(50, 100, 226, 415);
        JPanel contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
        setContentPane(contentPane);
        contentPane.setLayout(null);

        registerLabel(pc, 95, 15, 89, 26, 23, Color.BLUE);
        registerLabel(instruPc, 13, 50, 202, 31, 15, Color.BLUE);
        registerLabel(s, 40, 85, 70, 30, 23, Color.BLUE);
        registerLabel(u, 145, 85, 70, 30, 23, Color.BLUE);
        registerLabel(a, 40, 141, 46, 30, 23, Color.BLUE);
        registerLabel(b, 40, 225, 46, 30, 23, Color.BLUE);
        registerLabel(dp, 45, 281, 46, 30, 23, Color.BLUE);
        registerLabel(x, 30, 352, 76, 30, 23, Color.BLUE);
        registerLabel(y, 145, 353, 76, 30, 23, Color.BLUE);

        Color flagColor = new Color(0, 0, 160);
        registerLabel(e, 92, 281, 13, 31, 23, flagColor);
        registerLabel(f, 105, 281, 13, 31, 23, flagColor);
        registerLabel(h, 117, 281, 13, 31, 23, flagColor);
        registerLabel(i, 130, 281, 13, 31, 23, flagColor);
        registerLabel(n, 143, 281, 13, 31, 23, flagColor);
        registerLabel(z, 156, 281, 13, 31, 23, flagColor);
        registerLabel(v, 169, 281, 13, 31, 23, flagColor);
        registerLabel(c, 182, 281, 13, 31, 23, flagColor);

        JLabel background = new JLabel();
        URL url = ArchitecteInterne.class.getResource("/UPanle.png");
        background.setIcon(url != null ? new ImageIcon(url) : new ImageIcon("UPanle.png"));
        background.setBounds(2, 2, 210, 380);
        contentPane.add(background);
        applyLanguage();
    }

    /** Met a jour le titre et l'orientation selon la langue courante. */
    public void applyLanguage() {
        setTitle(L.t("cpu.title"));
        applyComponentOrientation(L.orientation());
        revalidate();
        repaint();
    }

    private void registerLabel(JLabel label, int x, int y, int w, int h, int size, Color color) {
        label.setFont(new Font("Tahoma", Font.PLAIN, size));
        label.setForeground(color);
        label.setBounds(x, y, w, h);
        getContentPane().add(label);
    }

    public void refresh(Simulator sim) {
        pc.setText(hex(sim.getPC(), 4));
        String txt = sim.getLastInstructionText();
        if (txt.length() > 26) {
            txt = txt.substring(0, 25) + "...";
        }
        instruPc.setText(txt);
        a.setText(hex(sim.getA(), 2));
        b.setText(hex(sim.getB(), 2));
        dp.setText(hex(sim.getDP(), 2));
        x.setText(hex(sim.getX(), 4));
        y.setText(hex(sim.getY(), 4));
        s.setText(hex(sim.getS(), 4));
        u.setText(hex(sim.getU(), 4));
        setFlag(e, sim.isE());
        setFlag(f, sim.isF());
        setFlag(h, sim.isH());
        setFlag(i, sim.isI());
        setFlag(n, sim.isN());
        setFlag(z, sim.isZ());
        setFlag(v, sim.isV());
        setFlag(c, sim.isC());
    }

    private void setFlag(JLabel label, boolean value) {
        label.setText(value ? "1" : "0");
    }

    public void reset() {
        pc.setText("1400");
        instruPc.setText("");
        s.setText("0000");
        u.setText("0000");
        a.setText("00");
        b.setText("00");
        dp.setText("00");
        x.setText("0000");
        y.setText("0000");
        e.setText("0");
        f.setText("0");
        h.setText("0");
        i.setText("0");
        n.setText("0");
        z.setText("1");
        v.setText("0");
        c.setText("0");
    }

    private static String hex(int value, int digits) {
        String s = Integer.toHexString(value).toUpperCase();
        while (s.length() < digits) {
            s = "0" + s;
        }
        if (s.length() > digits) {
            s = s.substring(s.length() - digits);
        }
        return s;
    }
}
