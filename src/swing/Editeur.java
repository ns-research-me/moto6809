package swing;

import java.awt.Color;
import java.awt.Font;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;

/**
 * Editeur de code assembleur 6809 : saisie du programme, execution complete
 * ou pas-a-pas, avec surlignage de la ligne executee.
 */
public class Editeur extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final int MAX_STEPS_EN_RAFALE = Simulator.DEFAULT_MAX_STEPS;

    private final Simulator sim;
    private final ArchitecteInterne cpu;
    private final Programme programme;
    private final RAM ram;
    private final ROM rom;

    private final JTextArea textArea = new JTextArea();
    private final JButton exec = new JButton();
    private final JButton pasAPas = new JButton();
    private final JButton nouveau = new JButton();
    private final JLabel status = new JLabel(" ");

    private final Highlighter highlighter;
    private final Highlighter.HighlightPainter painter;

    private String loadedSource = null;
    private boolean busy = false;

    public Editeur(Simulator sim, ArchitecteInterne cpu, Programme programme, RAM ram, ROM rom) {
        this.sim = sim;
        this.cpu = cpu;
        this.programme = programme;
        this.ram = ram;
        this.rom = rom;

        setAlwaysOnTop(true);
        setResizable(false);
        setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        setBounds(1000, 120, 265, 340);
        JPanel contentPane = new JPanel();
        contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));
        setContentPane(contentPane);
        contentPane.setLayout(null);

        nouveau.setBounds(10, 5, 240, 24);
        contentPane.add(nouveau);

        pasAPas.setBounds(10, 32, 116, 24);
        contentPane.add(pasAPas);

        exec.setBounds(134, 32, 116, 24);
        contentPane.add(exec);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setBounds(10, 62, 240, 230);
        contentPane.add(scrollPane);

        status.setBounds(10, 295, 240, 20);
        status.setFont(new Font("Tahoma", Font.PLAIN, 11));
        contentPane.add(status);

        highlighter = textArea.getHighlighter();
        painter = new DefaultHighlighter.DefaultHighlightPainter(Color.CYAN);

        nouveau.addActionListener(e -> actionNouveau());
        pasAPas.addActionListener(e -> actionPasAPas());
        exec.addActionListener(e -> actionExecuter());

        applyLanguage();
    }

    /** Met a jour les textes de la fenetre selon la langue courante. */
    public void applyLanguage() {
        setTitle(L.t("ed.title"));
        exec.setText(L.t("ed.run"));
        pasAPas.setText(L.t("ed.step"));
        nouveau.setText(L.t("ed.new"));
        status.setText(L.t("ed.ready"));
        textArea.setFont(new Font(L.isRtl() ? "Tahoma" : "Consolas", Font.PLAIN, 13));
        applyComponentOrientation(L.orientation());
        revalidate();
        repaint();
    }

    // ------------------------------------------------------------------
    // Actions
    // ------------------------------------------------------------------

    private void actionNouveau() {
        textArea.setText("");
        resetSimulation();
        status.setText(L.t("ed.newStatus"));
        textArea.requestFocusInWindow();
    }

    private void actionExecuter() {
        if (busy) {
            return;
        }
        String source = textArea.getText();
        if (source.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, L.t("ed.needProgram"),
                    L.t("ed.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        busy = true;
        setButtonsEnabled(false);
        try {
            if (sim.getStatus() == Simulator.Status.ENDED || sim.getStatus() == Simulator.Status.EMPTY
                    || loadedSource == null || !loadedSource.equals(source)) {
                charger(source);
            }
            int steps = 0;
            while (sim.getStatus() != Simulator.Status.ENDED) {
                if (steps >= MAX_STEPS_EN_RAFALE) {
                    throw new Simulator.SimException(0, L.t("sim.stepLimit", MAX_STEPS_EN_RAFALE));
                }
                boolean more = sim.step();
                steps++;
                if (sim.getLastExecutedLine() >= 0) {
                    programme.append(String.format("%04X", sim.getLastInstructionAddr()),
                            sim.getLastInstructionText());
                    highlightLine(sim.getLastExecutedLine());
                }
                if (!more) {
                    break;
                }
            }
            rafraichirTout();
            status.setText(L.t("ed.done", sim.getStepsExecuted()));
        } catch (Simulator.SimException e) {
            afficherErreur(e.getMessage());
        } catch (RuntimeException e) {
            afficherErreur(L.t("ed.unexpected", e));
        } finally {
            busy = false;
            setButtonsEnabled(true);
        }
    }

    private void actionPasAPas() {
        if (busy) {
            return;
        }
        String source = textArea.getText();
        if (source.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, L.t("ed.needProgram"),
                    L.t("ed.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            if (sim.getStatus() == Simulator.Status.ENDED || sim.getStatus() == Simulator.Status.EMPTY
                    || loadedSource == null || !loadedSource.equals(source)) {
                charger(source);
            }
            if (sim.getStatus() == Simulator.Status.READY) {
                boolean more = sim.step();
                int line = sim.getLastExecutedLine();
                if (line >= 0) {
                    programme.append(String.format("%04X", sim.getLastInstructionAddr()),
                            sim.getLastInstructionText());
                    highlightLine(line);
                }
                rafraichirTout();
                if (!more || sim.getStatus() == Simulator.Status.ENDED) {
                    status.setText(L.t("ed.done", sim.getStepsExecuted()));
                } else {
                    status.setText(L.t("ed.stepStatus", String.format("%04X", sim.getPC())));
                }
            }
        } catch (Simulator.SimException e) {
            afficherErreur(e.getMessage());
        } catch (RuntimeException e) {
            afficherErreur(L.t("ed.unexpected", e));
        }
    }

    // ------------------------------------------------------------------
    // Outils internes
    // ------------------------------------------------------------------

    private void charger(String source) throws Simulator.SimException {
        sim.load(source);
        loadedSource = source;
        programme.clear();
        highlighter.removeAllHighlights();
        textArea.setSelectionStart(0);
        textArea.setSelectionEnd(0);
        rafraichirTout();
        if (sim.getStatus() == Simulator.Status.EMPTY) {
            throw new Simulator.SimException(0, L.t("sim.noExec"));
        }
    }

    private void rafraichirTout() {
        cpu.refresh(sim);
        ram.refresh();
        rom.refresh();
    }

    private void resetSimulation() {
        try {
            sim.load("");
        } catch (Simulator.SimException ignored) {
            // ne peut pas arriver avec une source vide
        }
        loadedSource = null;
        programme.clear();
        highlighter.removeAllHighlights();
        cpu.reset();
        ram.refresh();
        rom.refresh();
        setButtonsEnabled(true);
    }

    private void setButtonsEnabled(boolean enabled) {
        exec.setEnabled(enabled);
        pasAPas.setEnabled(enabled);
        nouveau.setEnabled(enabled);
    }

    private void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, L.t("ed.errorTitle"), JOptionPane.ERROR_MESSAGE);
        resetSimulation();
        status.setText(L.t("ed.errorStatus"));
    }

    private void highlightLine(int lineIndex) {
        try {
            if (lineIndex < 0 || lineIndex >= textArea.getLineCount()) {
                return;
            }
            highlighter.removeAllHighlights();
            int start = textArea.getLineStartOffset(lineIndex);
            int end = textArea.getLineEndOffset(lineIndex);
            highlighter.addHighlight(start, end, painter);
            textArea.setCaretPosition(start);
        } catch (BadLocationException ignored) {
            // ligne hors du texte courant
        }
    }

    public Simulator getSimulator() {
        return sim;
    }
}
