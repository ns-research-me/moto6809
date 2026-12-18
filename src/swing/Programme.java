package swing;

import java.awt.BorderLayout;
import java.awt.Font;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/**
 * Fenetre "Programme" : trace des instructions executees et de leur adresse
 * en ROM.
 */
public class Programme extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int MAX_LINES = 5000;

    private final JTextArea textArea = new JTextArea();
    private int lineCount = 0;

    public Programme() {
        setResizable(false);
        setAlwaysOnTop(true);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setBounds(280, 120, 250, 300);
        textArea.setEditable(false);
        getContentPane().setLayout(new BorderLayout(0, 0));
        getContentPane().add(new JScrollPane(textArea), BorderLayout.CENTER);
        applyLanguage();
    }

    /** Met a jour le titre, la police et l'orientation selon la langue courante. */
    public void applyLanguage() {
        setTitle(L.t("prog.title"));
        textArea.setFont(new Font(L.isRtl() ? "Tahoma" : "Consolas", Font.PLAIN, 12));
        applyComponentOrientation(L.orientation());
        revalidate();
        repaint();
    }

    public void append(String address, String instruction) {
        if (lineCount >= MAX_LINES) {
            textArea.setText("");
            lineCount = 0;
        }
        textArea.append(" " + address + "\t" + instruction + "\n");
        lineCount++;
        if (lineCount % 25 == 0) {
            textArea.setCaretPosition(textArea.getDocument().getLength());
        }
    }

    public void clear() {
        textArea.setText("");
        lineCount = 0;
    }
}
