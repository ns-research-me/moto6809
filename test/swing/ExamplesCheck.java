package swing;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Verifie que les programmes du dossier examples/ s'executent avec le bon resultat. */
public class ExamplesCheck {

    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (!cond) {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    private static Simulator runExample(String file) throws Exception {
        Path p = Paths.get("examples", file);
        String src = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
        Simulator s = new Simulator();
        s.load(src);
        return s;
    }

    public static void main(String[] args) throws Exception {
        Simulator s1 = runExample("01_addition.asm");
        s1.run(1000);
        check("01_addition A=$08", s1.getA() == 0x08);
        check("01_addition mem[$10]=$08", s1.read8(0x10) == 0x08);

        Simulator s2 = runExample("02_boucle.asm");
        s2.run(1000);
        check("02_boucle D=$000F", s2.getD() == 0x000F);
        check("02_boucle mem[$10..$11]=000F", s2.read8(0x10) == 0x00 && s2.read8(0x11) == 0x0F);

        Simulator s3 = runExample("03_memcpy.asm");
        s3.write8(0x0100, 0xDE);
        s3.write8(0x0101, 0xAD);
        s3.write8(0x0102, 0xBE);
        s3.write8(0x0103, 0xEF);
        s3.run(1000);
        check("03_memcpy copie", s3.read8(0x0200) == 0xDE && s3.read8(0x0201) == 0xAD
                && s3.read8(0x0202) == 0xBE && s3.read8(0x0203) == 0xEF);

        Simulator s4 = runExample("04_pile.asm");
        s4.run(1000);
        check("04_pile A=$AB", s4.getA() == 0xAB);
        check("04_pile X=$1234", s4.getX() == 0x1234);
        check("04_pile S=$0400", s4.getS() == 0x0400);

        Simulator s5 = runExample("05_sousprogramme.asm");
        s5.run(1000);
        check("05_sousprogramme A=$05", s5.getA() == 0x05);
        check("05_sousprogramme S=$0400", s5.getS() == 0x0400);

        Simulator s6 = runExample("06_donnees.asm");
        s6.run(1000);
        check("06_donnees DAA BCD=$42", s6.read8(0x10) == 0x42);
        check("06_donnees DB/LDX=$AB", s6.read8(0x11) == 0xAB);

        if (failed > 0) {
            System.out.println("Examples: " + failed + " echec(s)");
            System.exit(1);
        }
        System.out.println("Examples OK: 6/6");
    }
}
