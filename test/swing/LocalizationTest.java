package swing;

import java.awt.ComponentOrientation;
import java.awt.Window;
import java.lang.reflect.Field;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/** Verifie les versions francaise, anglaise et arabe (textes, erreurs, interface, RTL). */
public class LocalizationTest {

    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (!cond) {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    private static Object get(Object o, String field) throws Exception {
        Field f = o.getClass().getDeclaredField(field);
        f.setAccessible(true);
        return f.get(o);
    }

    private static String errorMessage() {
        try {
            new Simulator().load("FOO A\n");
            return "";
        } catch (Simulator.SimException e) {
            return e.getMessage();
        }
    }

    public static void main(String[] args) throws Exception {
        L.Lang[] langs = L.Lang.values();
        String[] keys = {"menu.editor", "menu.view", "menu.language", "ed.run", "ed.step", "ed.new",
                "cpu.title", "ed.done", "ed.ready", "ed.errorTitle", "err.line"};
        for (String k : keys) {
            for (L.Lang l : langs) {
                L.setLang(l);
                String v = L.t(k);
                check(k + " [" + l + "] non vide", v != null && !v.isEmpty() && !v.equals(k));
            }
        }

        L.setLang(L.Lang.FR);
        String fr = L.t("ed.run");
        L.setLang(L.Lang.EN);
        String en = L.t("ed.run");
        L.setLang(L.Lang.AR);
        String ar = L.t("ed.run");
        check("ed.run FR!=EN", !fr.equals(en));
        check("ed.run FR!=AR", !fr.equals(ar));
        check("ed.run EN!=AR", !en.equals(ar));

        L.setLang(L.Lang.EN);
        String enMsg = errorMessage();
        L.setLang(L.Lang.FR);
        String frMsg = errorMessage();
        L.setLang(L.Lang.AR);
        String arMsg = errorMessage();
        check("erreur EN", enMsg.startsWith("Line 1:"));
        check("erreur FR", frMsg.startsWith("Ligne 1"));
        check("erreur AR", arMsg.startsWith("السطر 1"));
        System.out.println("EN: " + enMsg);
        System.out.println("FR: " + frMsg);
        System.out.println("AR: " + arMsg);

        final Throwable[] error = new Throwable[1];
        SwingUtilities.invokeAndWait(() -> {
            try {
                Menu m = new Menu();
                m.setLanguage(L.Lang.AR);
                Object ed = get(m, "editeur");
                check("AR orientation RTL", m.getComponentOrientation() == ComponentOrientation.RIGHT_TO_LEFT);
                check("AR titre editeur", ((JFrame) ed).getTitle().equals("المحرر"));
                check("AR bouton executer", ((JButton) get(ed, "exec")).getText().equals("تشغيل"));
                check("AR titre architecture", ((JFrame) get(m, "architecte")).getTitle().contains("6809"));
                check("AR sous-titre", ((javax.swing.JLabel) get(m, "title")).getText().contains("محاكي"));

                m.setLanguage(L.Lang.EN);
                check("EN orientation LTR", m.getComponentOrientation() == ComponentOrientation.LEFT_TO_RIGHT);
                check("EN titre editeur", ((JFrame) ed).getTitle().equals("EDITOR"));
                check("EN bouton executer", ((JButton) get(ed, "exec")).getText().equals("Run"));
                check("EN sous-titre", ((javax.swing.JLabel) get(m, "title")).getText().contains("Simulator"));

                m.setLanguage(L.Lang.FR);
                check("FR titre editeur", ((JFrame) ed).getTitle().equals("EDITEUR"));
                check("FR bouton executer", ((JButton) get(ed, "exec")).getText().equals("Executer"));

                for (Window w : Window.getWindows()) {
                    w.dispose();
                }
            } catch (Throwable t) {
                error[0] = t;
            }
        });
        if (error[0] != null) {
            error[0].printStackTrace();
            System.exit(1);
        }

        if (failed > 0) {
            System.out.println("Localization: " + failed + " echec(s)");
            System.exit(1);
        }
        System.out.println("Localization OK (FR/EN/AR)");
        System.exit(0);
    }
}
