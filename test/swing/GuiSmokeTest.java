package swing;

import java.lang.reflect.Field;

import javax.swing.JButton;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/** Test de fumee de l'interface Swing (sans affichage manuel). */
public class GuiSmokeTest {

    private static void check(String name, boolean cond) {
        if (cond) {
            System.out.println("OK: " + name);
        } else {
            System.out.println("FAIL: " + name);
            System.exit(1);
        }
    }

    private static Object get(Object o, String field) throws Exception {
        Field f = o.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(o);
    }

    public static void main(String[] args) throws Exception {
        final Throwable[] error = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Simulator sim = new Simulator();
                ArchitecteInterne cpu = new ArchitecteInterne();
                Programme prog = new Programme();
                RAM ram = new RAM(sim);
                ROM rom = new ROM(sim);
                Editeur ed = new Editeur(sim, cpu, prog, ram, rom);
                JTextArea area = (JTextArea) get(ed, "textArea");
                JButton exec = (JButton) get(ed, "exec");
                JButton pas = (JButton) get(ed, "pasAPas");
                JButton nouveau = (JButton) get(ed, "nouveau");

                ed.setVisible(true);
                cpu.setVisible(true);
                prog.setVisible(true);
                ram.setVisible(true);
                rom.setVisible(true);

                area.setText("ORG $1400\nLDA #$05\nADDA #$03\nSTA $0010\nEND\n");
                exec.doClick();
                check("execution GUI terminee", sim.isEnded());
                check("execution GUI A=08", sim.getA() == 0x08);
                check("execution GUI RAM[$10]=08", sim.read8(0x10) == 0x08);
                check("boutons actifs apres fin", exec.isEnabled() && pas.isEnabled());

                nouveau.doClick();
                check("nouveau vide l'editeur", area.getText().isEmpty());
                check("nouveau reinitialise le simulateur", sim.getStatus() == Simulator.Status.EMPTY);
                check("nouveau RAM[$10]=00", sim.read8(0x10) == 0x00);

                area.setText("ORG $1400\nLDA #$01\nINCA\nEND\n");
                pas.doClick();
                check("pas-a-pas 1 : A=01", sim.getA() == 0x01);
                check("pas-a-pas 1 : pas encore fini", !sim.isEnded());
                pas.doClick();
                check("pas-a-pas 2 : A=02", sim.getA() == 0x02);
                pas.doClick();
                check("pas-a-pas 3 : fini", sim.isEnded());

                ed.dispose();
                cpu.dispose();
                prog.dispose();
                ram.dispose();
                rom.dispose();
            } catch (Throwable t) {
                error[0] = t;
            }
        });
        if (error[0] != null) {
            error[0].printStackTrace();
            System.exit(1);
        }
        // Le Menu complet (avec son menu) doit aussi se construire sans erreur.
        SwingUtilities.invokeAndWait(() -> {
            Menu m = new Menu();
            check("Menu construit", m.getTitle().contains("6809"));
            for (java.awt.Window w : java.awt.Window.getWindows()) {
                w.dispose();
            }
        });
        System.out.println("GUI smoke test OK");
        System.exit(0);
    }
}
