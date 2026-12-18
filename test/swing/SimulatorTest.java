package swing;

public class SimulatorTest {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(String name, boolean cond) {
        if (cond) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    private static void checkEq(String name, int expected, int actual) {
        if (expected == actual) {
            passed++;
        } else {
            failed++;
            System.out.printf("FAIL: %s (attendu $%X, obtenu $%X)%n", name, expected, actual);
        }
    }

    private static Simulator load(String src) throws Exception {
        Simulator s = new Simulator();
        s.load(src);
        return s;
    }

    public static void main(String[] args) throws Exception {
        // 1. Chargement, LD/ADD/ST, flags
        {
            Simulator s = load("ORG $1400\n"
                    + "LDA #$05\n"
                    + "LDB #$03\n"
                    + "ADDA #$02\n"
                    + "ADDB #$FF\n"
                    + "STD $0020\n"
                    + "LDA $20\n"
                    + "END\n");
            s.run(100);
            checkEq("ADDA resultat", 0x07, s.getA());
            checkEq("ADDB resultat", 0x02, s.getB());
            checkEq("ADDB carry", 1, s.isC() ? 1 : 0);
            checkEq("STD $20 (haut)", 0x07, s.read8(0x20));
            checkEq("STD $21 (bas)", 0x02, s.read8(0x21));
            checkEq("RAM visible", 0x07, s.read8(0x20));
        }

        // 2. Boucle avec etiquette, DEX/BNE
        {
            Simulator s = load("ORG $1400\n"
                    + "LDS #$0400\n"
                    + "LDD #$0000\n"
                    + "LDX #$0005\n"
                    + "loop: ADDD #$0003\n"
                    + "LEAX -1,X\n"
                    + "BNE loop\n"
                    + "STD $0010\n"
                    + "END\n");
            s.run(100);
            checkEq("boucle D", 15, s.getD());
            checkEq("boucle X", 0, s.getX());
            checkEq("boucle mem $10", 0x00, s.read8(0x10));
            checkEq("boucle mem $11", 0x0F, s.read8(0x11));
            check("boucle terminee", s.isEnded());
        }

        // 3. Indexe, post-incrementation, pile
        {
            Simulator s = load("ORG $1400\n"
                    + "LDS #$0400\n"
                    + "LDX #$0010\n"
                    + "LDA #$AB\n"
                    + "STA ,X+\n"
                    + "STA ,X+\n"
                    + "PSHS A,B,X\n"
                    + "CLRA\n"
                    + "CLRB\n"
                    + "LDX #$0000\n"
                    + "PULS A,B,X\n"
                    + "END\n");
            s.run(100);
            checkEq("STA ,X+ 1", 0xAB, s.read8(0x10));
            checkEq("STA ,X+ 2", 0xAB, s.read8(0x11));
            checkEq("PULS X", 0x0012, s.getX());
            checkEq("PULS A", 0xAB, s.getA());
            checkEq("PULS B", 0x00, s.getB());
            checkEq("S restaure", 0x0400, s.getS());
        }

        // 4. TFR/EXG/MUL/ABX
        {
            Simulator s = load("ORG $1400\n"
                    + "LDA #$03\n"
                    + "LDB #$04\n"
                    + "MUL\n"
                    + "TFR D,X\n"
                    + "ABX\n"
                    + "EXG A,B\n"
                    + "END\n");
            s.run(100);
            // MUL : D = 0x000C (A=00, B=0C) ; TFR D,X -> X=000C ; ABX -> X=000C+0C=0018 ;
            // EXG A,B -> A=0C, B=00 -> D=0C00
            checkEq("MUL D (apres EXG)", 0x0C00, s.getD());
            checkEq("ABX X", 0x18, s.getX());
            checkEq("EXG A", 0x0C, s.getA());
            checkEq("EXG B", 0x00, s.getB());
        }

        // 5. Branchements signes
        {
            Simulator s = load("ORG $1400\n"
                    + "LDA #$05\n"
                    + "CMPA #$06\n"
                    + "BLT ok1\n"
                    + "LDA #$FF\n"
                    + "ok1: LDA #$FB\n"      // -5
                    + "CMPA #$03\n"
                    + "BLT ok2\n"
                    + "LDA #$EE\n"
                    + "ok2: BGT erreur\n"
                    + "BRA fin\n"
                    + "erreur: LDA #$DD\n"
                    + "fin: END\n");
            s.run(100);
            checkEq("BLT signe", 0xFB, s.getA());
        }

        // 6. Flags ASL/ASR et CMP egaux
        {
            Simulator s = load("ORG $1400\n"
                    + "LDA #$81\n"
                    + "ASLA\n"
                    + "ASRA\n"
                    + "LDB #$05\n"
                    + "CMPB #$05\n"
                    + "BEQ egal\n"
                    + "LDA #$00\n"
                    + "egal: NOP\n"
                    + "END\n");
            s.run(100);
            checkEq("ASL/ASR A", 0x01, s.getA());
            check("ASR carry = 0", !s.isC());
            check("BEQ pris", s.isZ());

            Simulator s2 = load("ORG $1400\nLDA #$80\nASLA\nEND\n");
            s2.run(10);
            checkEq("ASL $80 -> 00", 0x00, s2.getA());
            check("ASL carry = 1", s2.isC());
            check("ASL zero = 1", s2.isZ());
        }

        // 7. ORG alias $B000 et code machine ,X+
        {
            Simulator s = load("ORG $B000\n"
                    + "LDA ,X+\n"
                    + "STA ,Y+\n"
                    + "END\n");
            checkEq("ORG alias -> ROM 1400", 0xA6, s.read8(0x1400));
            checkEq("LDA ,X+ postbyte", 0x80, s.read8(0x1401));
            checkEq("STA ,Y+ opcode", 0xA7, s.read8(0x1402));
            checkEq("STA ,Y+ postbyte", 0xA0, s.read8(0x1403));
            checkEq("END opcode", 0x3F, s.read8(0x1404));
        }

        // 8. Encodage des modes indexes
        {
            Simulator s = load("ORG $1400\n"
                    + "LDA ,X\n"
                    + "LDA [,X]\n"
                    + "LDA 5,X\n"
                    + "LDA -2,X\n"
                    + "LDA $1234,X\n"
                    + "LDA A,X\n"
                    + "LDA B,Y\n"
                    + "LDA D,U\n"
                    + "LDA [$1234]\n"
                    + "END\n");
            checkEq("LDA ,X", 0x84, s.read8(0x1401));
            checkEq("LDA [,X]", 0x94, s.read8(0x1403));
            checkEq("LDA 5,X", 0x05, s.read8(0x1405));
            checkEq("LDA -2,X", 0x1E, s.read8(0x1407));
            checkEq("LDA $1234,X op", 0x89, s.read8(0x1409));
            checkEq("LDA $1234,X hi", 0x12, s.read8(0x140A));
            checkEq("LDA $1234,X lo", 0x34, s.read8(0x140B));
            checkEq("LDA A,X", 0x86, s.read8(0x140D));
            checkEq("LDA B,Y", 0xA5, s.read8(0x140F));
            checkEq("LDA D,U", 0xCB, s.read8(0x1411));
            checkEq("LDA [$1234] postbyte", 0x9F, s.read8(0x1413));
        }

        // 9. Indirect et page directe (DP)
        {
            Simulator s = load("ORG $1400\n"
                    + "LDD #$0030\n"
                    + "STD $0050\n"
                    + "LDA #$AA\n"
                    + "STA [$0050]\n"
                    + "CLRA\n"
                    + "LDA [$0050]\n"
                    + "LDA #$20\n"
                    + "TFR A,DP\n"
                    + "LDA #$55\n"
                    + "STA $05\n"
                    + "END\n");
            s.run(100);
            checkEq("indirect ecriture", 0xAA, s.read8(0x30));
            checkEq("DP = $20", 0x20, s.getDP());
            checkEq("STA $05 via DP", 0x55, s.read8(0x2005));
        }

        // 10. JSR/RTS et BSR/RTS
        {
            Simulator s = load("ORG $1400\n"
                    + "LDS #$0400\n"
                    + "LDA #$01\n"
                    + "JSR sub\n"
                    + "BSR sub\n"
                    + "BRA done\n"
                    + "sub: ADDA #$02\n"
                    + "RTS\n"
                    + "done: END\n");
            s.run(100);
            checkEq("JSR+BSR A", 0x05, s.getA());
            checkEq("S restaure apres RTS", 0x0400, s.getS());
        }

        // 11. Memcpy (exemple Wikipedia adapte)
        {
            Simulator s = load("ORG $1400\n"
                    + "LDX #$0100\n"
                    + "LDY #$0200\n"
                    + "LDB #$04\n"
                    + "MEMCPY: LDA ,X+\n"
                    + "STA ,Y+\n"
                    + "DECB\n"
                    + "BNE MEMCPY\n"
                    + "END\n");
            s.write8(0x0100, 0x11);
            s.write8(0x0101, 0x22);
            s.write8(0x0102, 0x33);
            s.write8(0x0103, 0x44);
            s.run(100);
            checkEq("memcpy[0]", 0x11, s.read8(0x0200));
            checkEq("memcpy[1]", 0x22, s.read8(0x0201));
            checkEq("memcpy[2]", 0x33, s.read8(0x0202));
            checkEq("memcpy[3]", 0x44, s.read8(0x0203));
            checkEq("memcpy B", 0, s.getB());
        }

        // 12. Pas-a-pas
        {
            Simulator s = load("ORG $1400\n"
                    + "LDA #$01\n"
                    + "INCA\n"
                    + "INCA\n"
                    + "END\n");
            check("status READY", s.getStatus() == Simulator.Status.READY);
            s.step();
            checkEq("step1", 0x01, s.getA());
            check("pas fini", s.getStatus() == Simulator.Status.READY);
            s.step();
            s.step();
            checkEq("step3", 0x03, s.getA());
            s.step();
            check("status ENDED", s.getStatus() == Simulator.Status.ENDED);
        }

        // 13. Erreurs d'assemblage / execution
        {
            boolean thrown = false;
            try {
                load("ORG $1400\nFOO A\nEND\n");
            } catch (Simulator.SimException e) {
                thrown = true;
            }
            check("mnemonic inconnu -> erreur", thrown);

            thrown = false;
            try {
                load("ORG $1400\nLDA #$123\nEND\n");
            } catch (Simulator.SimException e) {
                thrown = true;
            }
            check("immediat 8 bits trop grand -> erreur", thrown);

            thrown = false;
            try {
                load("ORG $1400\nBRA loin\n" + repeat("NOP\n", 130) + "loin: END\n");
            } catch (Simulator.SimException e) {
                thrown = true;
            }
            check("branchement hors portee -> erreur", thrown);

            thrown = false;
            Simulator s = load("ORG $1400\nloop: BRA loop\nEND\n");
            try {
                s.run(50);
            } catch (Simulator.SimException e) {
                thrown = true;
            }
            check("boucle infinie -> limite", thrown);
        }

        // 14. Commentaires, etiquettes sur ligne d'instruction, casse
        {
            Simulator s = load("  ORG $1400\n; commentaire\nStart: lda #$7f ; charge\n  sta $0010\n  end\n");
            s.run(50);
            checkEq("commentaires/casse", 0x7F, s.read8(0x10));
        }

        // 15. PSH/PUL U, TFR X,Y, ASL memoire, INC/DEC memoire
        {
            Simulator s = load("ORG $1400\n"
                    + "LDU #$0300\n"
                    + "LDX #$1234\n"
                    + "PSHU X\n"
                    + "LDX #$0000\n"
                    + "PULU X\n"
                    + "INC $0010\n"
                    + "INC $0010\n"
                    + "DEC $0010\n"
                    + "ASL $0010\n"
                    + "END\n");
            s.run(100);
            checkEq("PSHU/PULU X", 0x1234, s.getX());
            checkEq("INC/INC/DEC/ASL mem", 0x02, s.read8(0x10));
        }

        // 17. Instructions ajoutees d'apres la liste officielle de l'auteur
        {
            // ADCA / SBCA avec retenue
            Simulator s = load("ORG $1400\n"
                    + "LDA #$FF\n"
                    + "ADDA #$01\n"   // A=00, C=1
                    + "LDA #$10\n"
                    + "ADCA #$05\n"   // 0x10+0x05+1 = 0x16
                    + "STA $0020\n"
                    + "LDB #$00\n"
                    + "SUBB #$01\n"   // B=FF, C=1 (emprunt)
                    + "LDB #$10\n"
                    + "SBCB #$05\n"   // 0x10-0x05-1 = 0x0A
                    + "STB $0021\n"
                    + "END\n");
            s.run(100);
            checkEq("ADCA avec retenue", 0x16, s.read8(0x20));
            checkEq("SBCB avec emprunt", 0x0A, s.read8(0x21));
        }
        {
            // BITA / BITB / EORA / EORB
            Simulator s = load("ORG $1400\n"
                    + "LDA #$F0\n"
                    + "BITA #$0F\n"   // A & 0x0F = 0 -> Z=1, A inchange
                    + "BNE err\n"
                    + "BITA #$10\n"   // 0xF0 & 0x10 = 0x10 -> Z=0
                    + "BEQ err\n"
                    + "STA $0023\n"   // A doit toujours valoir F0
                    + "LDB #$AA\n"
                    + "EORB #$FF\n"   // B=0x55
                    + "LDA #$AA\n"
                    + "EORA #$0F\n"   // A=0xA5
                    + "STA $0024\n"
                    + "BRA ok\n"
                    + "err: LDA #$EE\n"
                    + "ok: END\n");
            s.run(100);
            checkEq("BITA ne modifie pas A", 0xF0, s.read8(0x23));
            checkEq("EORA", 0xA5, s.read8(0x24));
            checkEq("EORB", 0x55, s.getB());
            checkEq("EORA (A final)", 0xA5, s.getA());
        }
        {
            // LSR logique vs ASR arithmetique
            Simulator s = load("ORG $1400\n"
                    + "LDA #$81\n"
                    + "LSRA\n"        // 0x40, C=1
                    + "STA $0020\n"
                    + "LDA #$81\n"
                    + "ASRA\n"        // 0xC0, C=1
                    + "STA $0021\n"
                    + "LDB #$80\n"
                    + "LSRB\n"        // 0x40, C=0
                    + "STB $0022\n"
                    + "END\n");
            s.run(100);
            checkEq("LSRA", 0x40, s.read8(0x20));
            checkEq("ASRA", 0xC0, s.read8(0x21));
            checkEq("LSRB", 0x40, s.read8(0x22));
        }
        {
            // TSTA / TSTB / TST memoire
            Simulator s = load("ORG $1400\n"
                    + "LDA #$00\n"
                    + "TSTA\n"        // Z=1, N=0
                    + "BNE err1\n"
                    + "LDB #$00\n"
                    + "LDA #$80\n"
                    + "STA $0020\n"
                    + "TST $0020\n"   // N=1, Z=0, C=0
                    + "BPL err1\n"
                    + "BRA ok\n"
                    + "err1: LDA #$EE\n"
                    + "ok: TSTB\n"
                    + "END\n");
            s.run(100);
            checkEq("TST memoire ne modifie pas la memoire", 0x80, s.read8(0x20));
            checkEq("TSTA/B/TST branches", 0x80, s.getA());
            check("TST B: Z=1", s.isZ());
        }
        {
            // DAA : 15 + 27 = 42 en BCD
            Simulator s = load("ORG $1400\n"
                    + "LDA #$15\n"
                    + "ADDA #$27\n"
                    + "DAA\n"
                    + "STA $0020\n"
                    + "LDA #$99\n"
                    + "ADDA #$01\n"
                    + "DAA\n"
                    + "STA $0021\n"
                    + "END\n");
            s.run(100);
            checkEq("DAA 15+27", 0x42, s.read8(0x20));
            checkEq("DAA 99+01", 0x00, s.read8(0x21));
            check("DAA retenue", s.isC());
        }
        {
            // BRN, BHS, BLO
            Simulator s = load("ORG $1400\n"
                    + "LDA #$05\n"
                    + "CMPA #$05\n"   // Z=1, C=0
                    + "BHS ok1\n"     // C=0 -> pris (alias BCC)
                    + "LDA #$EE\n"
                    + "ok1: BLO err\n" // C=0 -> non pris (alias BCS)
                    + "BRN err\n"      // jamais pris
                    + "BRA ok2\n"
                    + "err: LDA #$DD\n"
                    + "ok2: END\n");
            s.run(100);
            checkEq("BHS/BLO/BRN", 0x05, s.getA());
            checkEq("opcode BHS (alias BCC)", 0x24, s.read8(0x1404));
            checkEq("opcode BLO (alias BCS)", 0x25, s.read8(0x1408));
            checkEq("opcode BRN", 0x21, s.read8(0x140A));
        }
        {
            // EQU, DB et immediat symbolique
            Simulator s = load("CONST EQU $0010\n"
                    + "ORG $1400\n"
                    + "LDA #$2A\n"
                    + "STA CONST\n"
                    + "LDA #CONST\n"
                    + "STA $0021\n"
                    + "LDX #DATA\n"
                    + "LDA ,X\n"
                    + "STA $0022\n"
                    + "END\n"
                    + "DATA: DB $11,$22,\"AB\"\n");
            s.run(100);
            checkEq("EQU adresse", 0x2A, s.read8(0x10));
            checkEq("EQU immediat", 0x10, s.read8(0x21));
            checkEq("DB + LDX #DATA + LDA ,X", 0x11, s.read8(0x22));
            // DATA est place apres END : verifier les octets dans la ROM
            Simulator s2 = load("ORG $1400\nLDA #$00\nEND\nDATA: DB $11,$22,\"AB\"\n");
            int dataAddr = 0x1403;
            checkEq("DB octet 0", 0x11, s2.read8(dataAddr));
            checkEq("DB octet 1", 0x22, s2.read8(dataAddr + 1));
            checkEq("DB octet 2 (A)", 0x41, s2.read8(dataAddr + 2));
            checkEq("DB octet 3 (B)", 0x42, s2.read8(dataAddr + 3));
        }
        {
            // CWAI : ET logique sur CC puis arret
            Simulator s = load("ORG $1400\n"
                    + "ORCC #$01\n"    // C=1
                    + "CWAI #$FE\n"    // C=0 puis arret
                    + "LDA #$55\n"
                    + "END\n");
            s.run(100);
            check("CWAI termine", s.isEnded());
            check("CWAI modifie CC", !s.isC());
            checkEq("CWAI n'execute pas la suite", 0x00, s.getA());
            checkEq("opcode CWAI", 0x3C, s.read8(0x1402));
            checkEq("masque CWAI", 0xFE, s.read8(0x1403));
        }
        {
            // Verification de quelques opcodes dans la ROM
            Simulator s = load("ORG $1400\n"
                    + "ADCA #$01\n"
                    + "EORA #$02\n"
                    + "LSRA\n"
                    + "LSR $10\n"
                    + "TSTA\n"
                    + "DAA\n"
                    + "END\n");
            checkEq("opcode ADCA imm", 0x89, s.read8(0x1400));
            checkEq("opcode EORA imm", 0x88, s.read8(0x1402));
            checkEq("opcode LSRA", 0x44, s.read8(0x1404));
            checkEq("opcode LSR direct", 0x04, s.read8(0x1405));
            checkEq("opcode TSTA", 0x4D, s.read8(0x1407));
            checkEq("opcode DAA", 0x19, s.read8(0x1408));
        }

        // 16. SUBD / ADDD 16 bits et retenue
        {
            Simulator s = load("ORG $1400\n"
                    + "LDD #$0001\n"
                    + "SUBD #$0002\n"
                    + "STD $0020\n"
                    + "END\n");
            s.run(50);
            checkEq("SUBD resultat", 0xFFFF, s.getD());
            check("SUBD borrow C=1", s.isC());
            check("SUBD negatif N=1", s.isN());
            checkEq("SUBD memoire", 0xFF, s.read8(0x20));
        }

        System.out.println("Tests OK: " + passed + "  Echecs: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }
}
