package swing;

import java.awt.Color;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Fenetre principale du simulateur MOTO-ROLA 6809.
 *
 * Ouvre l'editeur, la vue "Architecture interne" et les fenetres
 * d'affichage Programme / RAM / ROM. Un menu permet de basculer l'interface
 * entre le francais, l'anglais et l'arabe.
 */
public class Menu extends JFrame {

    private static final long serialVersionUID = 1L;

    private final Simulator sim = new Simulator();
    private final ArchitecteInterne architecte = new ArchitecteInterne();
    private final Programme programme = new Programme();
    private final RAM ram = new RAM(sim);
    private final ROM rom = new ROM(sim);
    private final Editeur editeur = new Editeur(sim, architecte, programme, ram, rom);

    private final JButton editeurItem = new JButton();
    private final JMenu affichageMenu = new JMenu();
    private final JCheckBoxMenuItem progItem = new JCheckBoxMenuItem();
    private final JCheckBoxMenuItem ramItem = new JCheckBoxMenuItem();
    private final JCheckBoxMenuItem romItem = new JCheckBoxMenuItem();
    private final JCheckBoxMenuItem cpuItem = new JCheckBoxMenuItem();
    private final JMenu languesMenu = new JMenu();
    private final JRadioButtonMenuItem frItem = new JRadioButtonMenuItem();
    private final JRadioButtonMenuItem enItem = new JRadioButtonMenuItem();
    private final JRadioButtonMenuItem arItem = new JRadioButtonMenuItem();
    private final JLabel title = new JLabel();

    public Menu() {
        setResizable(false);
        setFont(new Font("Berlin Sans FB", Font.BOLD, 14));
        setTitle("MOTO-ROLA 6809");
        setBounds(10, 10, 1240, 95);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JMenuBar menuBar = new JMenuBar();
        menuBar.setBorder(new EmptyBorder(5, 5, 5, 5));

        editeurItem.addActionListener(e -> editeur.setVisible(!editeur.isVisible()));
        menuBar.add(editeurItem);
        menuBar.add(Box.createHorizontalStrut(5));

        affichageMenu.setForeground(new Color(0, 0, 0));
        affichageMenu.setBorder(javax.swing.BorderFactory.createLineBorder(Color.BLACK, 1));

        progItem.addActionListener(e -> programme.setVisible(progItem.isSelected()));
        ramItem.addActionListener(e -> ram.setVisible(ramItem.isSelected()));
        romItem.addActionListener(e -> rom.setVisible(romItem.isSelected()));
        cpuItem.addActionListener(e -> architecte.setVisible(cpuItem.isSelected()));

        affichageMenu.add(progItem);
        affichageMenu.add(ramItem);
        affichageMenu.add(romItem);
        affichageMenu.add(cpuItem);
        menuBar.add(affichageMenu);
        menuBar.add(Box.createHorizontalStrut(5));

        ButtonGroup langGroup = new ButtonGroup();
        langGroup.add(frItem);
        langGroup.add(enItem);
        langGroup.add(arItem);
        frItem.addActionListener(e -> setLanguage(L.Lang.FR));
        enItem.addActionListener(e -> setLanguage(L.Lang.EN));
        arItem.addActionListener(e -> setLanguage(L.Lang.AR));
        languesMenu.add(frItem);
        languesMenu.add(enItem);
        languesMenu.add(arItem);
        menuBar.add(languesMenu);

        setJMenuBar(menuBar);
        title.setFont(new Font("Tahoma", Font.BOLD, 13));
        getContentPane().add(title);

        // Synchronise les cases a cocher lorsque l'utilisateur ferme une fenetre.
        programme.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                progItem.setSelected(false);
            }
        });
        ram.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                ramItem.setSelected(false);
            }
        });
        rom.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                romItem.setSelected(false);
            }
        });
        architecte.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cpuItem.setSelected(false);
            }
        });

        architecte.refresh(sim);
        cpuItem.setSelected(true);
        architecte.setVisible(true);
        editeur.setVisible(true);
        applyLanguage();
    }

    public void setLanguage(L.Lang lang) {
        L.setLang(lang);
        applyLanguage();
    }

    /** Met a jour tous les textes de l'application selon la langue courante. */
    public void applyLanguage() {
        editeurItem.setText(L.t("menu.editor"));
        affichageMenu.setText(L.t("menu.view"));
        progItem.setText(L.t("menu.program"));
        ramItem.setText(L.t("menu.ram"));
        romItem.setText(L.t("menu.rom"));
        cpuItem.setText(L.t("menu.cpu"));
        languesMenu.setText(L.t("menu.language"));
        frItem.setText(L.t("lang.fr"));
        enItem.setText(L.t("lang.en"));
        arItem.setText(L.t("lang.ar"));
        title.setText(L.t("app.subtitle"));
        switch (L.getLang()) {
            case FR: frItem.setSelected(true); break;
            case AR: arItem.setSelected(true); break;
            default: enItem.setSelected(true); break;
        }
        editeur.applyLanguage();
        architecte.applyLanguage();
        programme.applyLanguage();
        ram.applyLanguage();
        rom.applyLanguage();
        applyComponentOrientation(L.orientation());
        revalidate();
        repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Menu().setVisible(true));
    }
}
