package swing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Moteur de simulation Motorola 6809 (sous-ensemble pedagogique).
 *
 * Version reconstruite a partir du projet MOTO6809 (Bilal Zineddine,
 * Riadi Yahia, Sehlaoui Achraf, Senbati Nizar, Hamdani Yasmine).
 *
 * Le code source est assemble en deux passes dans la ROM (0x1400-0x17FF),
 * puis execute instruction par instruction. La RAM pedagogique occupe
 * 0x0000-0x03FF ; le reste de l'espace 64 Ko est utilisable comme memoire
 * (pile, donnees) sans plantage.
 */
public class Simulator {

    public static final int RAM_BASE = 0x0000;
    public static final int RAM_SIZE = 1024;
    public static final int ROM_BASE = 0x1400;
    public static final int ROM_SIZE = 1024;
    public static final int ROM_END = ROM_BASE + ROM_SIZE - 1;
    /** Alias accepte par ORG (adresse traditionnelle d'un moniteur 6809). */
    public static final int ROM_ALIAS_BASE = 0xB000;

    public static final int DEFAULT_MAX_STEPS = 100_000;

    public static class SimException extends Exception {
        private static final long serialVersionUID = 1L;
        private final int line; // 1-based

        public SimException(int line, String message) {
            super(line > 0 ? L.t("err.line", line, message) : message);
            this.line = line;
        }

        public int getLine() {
            return line;
        }
    }

    public enum Status {
        EMPTY, READY, ENDED
    }

    // ------------------------------------------------------------------
    // Etat du processeur
    // ------------------------------------------------------------------
    private int a, b, x, y, s, u, dp;
    private int pc;
    private boolean fE, fF, fH, fI, fN, fZ, fV, fC;
    private final byte[] mem = new byte[65536];

    // ------------------------------------------------------------------
    // Programme assemble
    // ------------------------------------------------------------------
    private Line[] lines = new Line[0];
    private final Map<String, Integer> labels = new HashMap<>();
    private final Map<Integer, Integer> addrToLine = new HashMap<>();
    private final List<Integer> callStack = new ArrayList<>();

    private int curLine = 0;
    private Status status = Status.EMPTY;
    private int stepsExecuted = 0;
    private int lastExecutedLine = -1;
    private int lastInstructionAddr = ROM_BASE;
    private String lastInstructionText = "";

    // ------------------------------------------------------------------
    // Constantes d'instructions
    // ------------------------------------------------------------------
    private static final int OP_NONE = 0;
    private static final int OP_LD = 1, OP_ST = 2, OP_ADD = 3, OP_SUB = 4, OP_CMP = 5;
    private static final int OP_AND = 6, OP_OR = 7;
    private static final int OP_CLR = 8, OP_INC = 9, OP_DEC = 10, OP_ASL = 11, OP_ASR = 12;
    private static final int OP_NEG = 13, OP_COM = 14, OP_ROL = 15, OP_ROR = 16;
    private static final int OP_MUL = 17, OP_ABX = 18, OP_TFR = 19, OP_EXG = 20;
    private static final int OP_PSH = 21, OP_PUL = 22;
    private static final int OP_BRA = 23, OP_JMP = 24, OP_SWI = 25, OP_NOP = 26;
    private static final int OP_END = 27, OP_ORG = 28, OP_ANDCC = 29, OP_ORCC = 30;
    private static final int OP_SEX = 31, OP_JSR = 32, OP_BSR = 33, OP_RTS = 34, OP_RTI = 35, OP_LEA = 36;
    private static final int OP_ADC = 37, OP_SBC = 38, OP_BIT = 39, OP_EOR = 40, OP_TST = 41;
    private static final int OP_DAA = 42, OP_CWAI = 43, OP_LSR = 44, OP_DB = 45;

    // Conditions de branchement
    private static final int C_BRA = 0, C_BCC = 1, C_BCS = 2, C_BEQ = 3, C_BNE = 4;
    private static final int C_BGE = 5, C_BLT = 6, C_BGT = 7, C_BLE = 8, C_BHI = 9;
    private static final int C_BLS = 10, C_BMI = 11, C_BPL = 12, C_BVC = 13, C_BVS = 14;
    private static final int C_BSR = 15, C_BRN = 16;

    private static final int[] BRANCH_OPCODES = {
            0x20, 0x24, 0x25, 0x27, 0x26, 0x2C, 0x2D, 0x2E, 0x2F, 0x22, 0x23, 0x2B, 0x2A, 0x28, 0x29, 0x8D, 0x21
    };

    private static final Map<String, Integer> BRANCH_NAMES = new HashMap<>();
    static {
        BRANCH_NAMES.put("BRA", C_BRA);
        BRANCH_NAMES.put("BCC", C_BCC);
        BRANCH_NAMES.put("BCS", C_BCS);
        BRANCH_NAMES.put("BEQ", C_BEQ);
        BRANCH_NAMES.put("BNE", C_BNE);
        BRANCH_NAMES.put("BGE", C_BGE);
        BRANCH_NAMES.put("BLT", C_BLT);
        BRANCH_NAMES.put("BGT", C_BGT);
        BRANCH_NAMES.put("BLE", C_BLE);
        BRANCH_NAMES.put("BHI", C_BHI);
        BRANCH_NAMES.put("BLS", C_BLS);
        BRANCH_NAMES.put("BMI", C_BMI);
        BRANCH_NAMES.put("BPL", C_BPL);
        BRANCH_NAMES.put("BVC", C_BVC);
        BRANCH_NAMES.put("BVS", C_BVS);
        BRANCH_NAMES.put("BSR", C_BSR);
        BRANCH_NAMES.put("BHS", C_BCC); // alias de BCC (superieur ou egal non signe)
        BRANCH_NAMES.put("BLO", C_BCS); // alias de BCS (inferieur non signe)
        BRANCH_NAMES.put("BRN", C_BRN); // branchement jamais pris
    }

    /**
     * Tables d'opcodes : { immediat, direct, etendu, indexe }.
     * Un tableau vide signifie que le mode n'existe pas pour l'instruction.
     */
    private static final Map<String, int[][]> OPS = new HashMap<>();
    static {
        put("LDA", new int[]{0x86}, new int[]{0x96}, new int[]{0xB6}, new int[]{0xA6});
        put("LDB", new int[]{0xC6}, new int[]{0xD6}, new int[]{0xF6}, new int[]{0xE6});
        put("LDD", new int[]{0xCC}, new int[]{0xDC}, new int[]{0xFC}, new int[]{0xEC});
        put("LDX", new int[]{0x8E}, new int[]{0x9E}, new int[]{0xBE}, new int[]{0xAE});
        put("LDY", new int[]{0x10, 0x8E}, new int[]{0x10, 0x9E}, new int[]{0x10, 0xBE}, new int[]{0x10, 0xAE});
        put("LDS", new int[]{0x10, 0xCE}, new int[]{0x10, 0xDE}, new int[]{0x10, 0xFE}, new int[]{0x10, 0xEE});
        put("LDU", new int[]{0xCE}, new int[]{0xDE}, new int[]{0xFE}, new int[]{0xEE});

        put("STA", new int[]{}, new int[]{0x97}, new int[]{0xB7}, new int[]{0xA7});
        put("STB", new int[]{}, new int[]{0xD7}, new int[]{0xF7}, new int[]{0xE7});
        put("STD", new int[]{}, new int[]{0xDD}, new int[]{0xFD}, new int[]{0xED});
        put("STX", new int[]{}, new int[]{0x9F}, new int[]{0xBF}, new int[]{0xAF});
        put("STY", new int[]{}, new int[]{0x10, 0x9F}, new int[]{0x10, 0xBF}, new int[]{0x10, 0xAF});
        put("STS", new int[]{}, new int[]{0x10, 0xDF}, new int[]{0x10, 0xFF}, new int[]{0x10, 0xEF});
        put("STU", new int[]{}, new int[]{0xDF}, new int[]{0xFF}, new int[]{0xEF});

        put("ADDA", new int[]{0x8B}, new int[]{0x9B}, new int[]{0xBB}, new int[]{0xAB});
        put("ADDB", new int[]{0xCB}, new int[]{0xDB}, new int[]{0xFB}, new int[]{0xEB});
        put("ADDD", new int[]{0xC3}, new int[]{0xD3}, new int[]{0xF3}, new int[]{0xE3});
        put("SUBA", new int[]{0x80}, new int[]{0x90}, new int[]{0xB0}, new int[]{0xA0});
        put("SUBB", new int[]{0xC0}, new int[]{0xD0}, new int[]{0xF0}, new int[]{0xE0});
        put("SUBD", new int[]{0x83}, new int[]{0x93}, new int[]{0xB3}, new int[]{0xA3});
        put("CMPA", new int[]{0x81}, new int[]{0x91}, new int[]{0xB1}, new int[]{0xA1});
        put("CMPB", new int[]{0xC1}, new int[]{0xD1}, new int[]{0xF1}, new int[]{0xE1});
        put("CMPD", new int[]{0x10, 0x83}, new int[]{0x10, 0x93}, new int[]{0x10, 0xB3}, new int[]{0x10, 0xA3});
        put("CMPX", new int[]{0x8C}, new int[]{0x9C}, new int[]{0xBC}, new int[]{0xAC});
        put("CMPY", new int[]{0x10, 0x8C}, new int[]{0x10, 0x9C}, new int[]{0x10, 0xBC}, new int[]{0x10, 0xAC});
        put("CMPS", new int[]{0x11, 0x8C}, new int[]{0x11, 0x9C}, new int[]{0x11, 0xBC}, new int[]{0x11, 0xAC});
        put("CMPU", new int[]{0x11, 0x83}, new int[]{0x11, 0x93}, new int[]{0x11, 0xB3}, new int[]{0x11, 0xA3});
        put("ANDA", new int[]{0x84}, new int[]{0x94}, new int[]{0xB4}, new int[]{0xA4});
        put("ANDB", new int[]{0xC4}, new int[]{0xD4}, new int[]{0xF4}, new int[]{0xE4});
        put("ORA", new int[]{0x8A}, new int[]{0x9A}, new int[]{0xBA}, new int[]{0xAA});
        put("ORB", new int[]{0xCA}, new int[]{0xDA}, new int[]{0xFA}, new int[]{0xEA});
        put("ADCA", new int[]{0x89}, new int[]{0x99}, new int[]{0xB9}, new int[]{0xA9});
        put("ADCB", new int[]{0xC9}, new int[]{0xD9}, new int[]{0xF9}, new int[]{0xE9});
        put("SBCA", new int[]{0x82}, new int[]{0x92}, new int[]{0xB2}, new int[]{0xA2});
        put("SBCB", new int[]{0xC2}, new int[]{0xD2}, new int[]{0xF2}, new int[]{0xE2});
        put("BITA", new int[]{0x85}, new int[]{0x95}, new int[]{0xB5}, new int[]{0xA5});
        put("BITB", new int[]{0xC5}, new int[]{0xD5}, new int[]{0xF5}, new int[]{0xE5});
        put("EORA", new int[]{0x88}, new int[]{0x98}, new int[]{0xB8}, new int[]{0xA8});
        put("EORB", new int[]{0xC8}, new int[]{0xD8}, new int[]{0xF8}, new int[]{0xE8});

        put("JMP", new int[]{}, new int[]{0x0E}, new int[]{0x7E}, new int[]{0x6E});
        put("JSR", new int[]{}, new int[]{0x9D}, new int[]{0xBD}, new int[]{0xAD});
    }

    private static void put(String name, int[] imm, int[] dir, int[] ext, int[] idx) {
        OPS.put(name, new int[][]{imm, dir, ext, idx});
    }

    // Instructions de lecture-modification-ecriture memoire : { direct, etendu, indexe }
    private static final Map<String, int[][]> RMW_MEM = new HashMap<>();
    // Instructions unaire sur A/B : { A, B }
    private static final Map<String, int[][]> RMW_REG = new HashMap<>();
    static {
        rmw("CLR", 0x0F, 0x7F, 0x6F, 0x4F, 0x5F);
        rmw("NEG", 0x00, 0x70, 0x60, 0x40, 0x50);
        rmw("COM", 0x03, 0x73, 0x63, 0x43, 0x53);
        rmw("INC", 0x0C, 0x7C, 0x6C, 0x4C, 0x5C);
        rmw("DEC", 0x0A, 0x7A, 0x6A, 0x4A, 0x5A);
        rmw("ASL", 0x08, 0x78, 0x68, 0x48, 0x58);
        rmw("LSL", 0x08, 0x78, 0x68, 0x48, 0x58);
        rmw("ASR", 0x07, 0x77, 0x67, 0x47, 0x57);
        rmw("LSR", 0x04, 0x74, 0x64, 0x44, 0x54);
        rmw("ROL", 0x09, 0x79, 0x69, 0x49, 0x59);
        rmw("ROR", 0x06, 0x76, 0x66, 0x46, 0x56);
        rmw("TST", 0x0D, 0x7D, 0x6D, 0x4D, 0x5D);
    }

    private static void rmw(String name, int dir, int ext, int idx, int a, int b) {
        RMW_MEM.put(name, new int[][]{{dir}, {ext}, {idx}});
        RMW_REG.put(name, new int[][]{{a}, {b}});
    }

    // ------------------------------------------------------------------
    // Representation d'une ligne source
    // ------------------------------------------------------------------
    private static final class Operand {
        static final int IMM = 1, DIR = 2, EXT = 3, IDX = 4, EXT_IND = 5;
        int kind;
        int imm;
        int value;      // offset direct (8 bits), adresse etendue, ou adresse indirecte
        String symbol;  // etiquette a resoudre (adressage etendu)
        int idxReg;     // 0=X, 1=Y, 2=U, 3=S
        int idxMode;    // 0 aucun, 1 R+, 2 R++, 3 -R, 4 --R
        char idxAcc;    // 'A', 'B', 'D' ou 0
        int idxOffset;
        boolean indirect;
    }

    private static final class Line {
        int no;                 // numero de ligne source (1-based)
        String text = "";       // texte de l'instruction (sans commentaire)
        boolean hasLabel;
        int op = OP_NONE;
        String reg = "";        // A, B, D, X, Y, S, U pour les instructions concernees
        Operand operand;
        int cond = -1;          // condition de branchement
        String targetSymbol;
        int targetValue = -1;
        int targetLine = -1;
        char tfrSrc, tfrDst;
        int pushMask;
        int[] dataBytes;
        int romAddr = -1;
        int length = 0;
        int orgTarget = -1;
    }

    private static final Pattern LABEL_PATTERN =
            Pattern.compile("^([A-Za-z_.][A-Za-z0-9_.]*)\\s*:(.*)$");
    private static final Pattern IDENT_PATTERN =
            Pattern.compile("[A-Za-z_.][A-Za-z0-9_.]*");
    private static final Pattern EQU_PATTERN =
            Pattern.compile("(?i)^([A-Za-z_.][A-Za-z0-9_.]*)\\s*:?\\s+EQU\\s+(.+)$");

    // ==================================================================
    // API publique
    // ==================================================================

    public Status getStatus() {
        return status;
    }

    public boolean isEnded() {
        return status == Status.ENDED;
    }

    public int getStepsExecuted() {
        return stepsExecuted;
    }

    public int getLastExecutedLine() {
        return lastExecutedLine;
    }

    public int getLastInstructionAddr() {
        return lastInstructionAddr;
    }

    public String getLastInstructionText() {
        return lastInstructionText;
    }

    public int getCurrentLine() {
        return curLine;
    }

    public int getLineCount() {
        return lines.length;
    }

    public int getA() { return a; }
    public int getB() { return b; }
    public int getD() { return ((a & 0xFF) << 8) | (b & 0xFF); }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getS() { return s; }
    public int getU() { return u; }
    public int getDP() { return dp; }
    public int getPC() { return pc; }

    public boolean isE() { return fE; }
    public boolean isF() { return fF; }
    public boolean isH() { return fH; }
    public boolean isI() { return fI; }
    public boolean isN() { return fN; }
    public boolean isZ() { return fZ; }
    public boolean isV() { return fV; }
    public boolean isC() { return fC; }

    public int getCC() {
        return (fE ? 0x80 : 0) | (fF ? 0x40 : 0) | (fH ? 0x20 : 0) | (fI ? 0x10 : 0)
                | (fN ? 0x08 : 0) | (fZ ? 0x04 : 0) | (fV ? 0x02 : 0) | (fC ? 0x01 : 0);
    }

    public void setCC(int cc) {
        fE = (cc & 0x80) != 0;
        fF = (cc & 0x40) != 0;
        fH = (cc & 0x20) != 0;
        fI = (cc & 0x10) != 0;
        fN = (cc & 0x08) != 0;
        fZ = (cc & 0x04) != 0;
        fV = (cc & 0x02) != 0;
        fC = (cc & 0x01) != 0;
    }

    public int read8(int addr) {
        return mem[addr & 0xFFFF] & 0xFF;
    }

    public int read16(int addr) {
        return (read8(addr) << 8) | read8(addr + 1);
    }

    public void write8(int addr, int value) {
        addr &= 0xFFFF;
        if (addr >= ROM_BASE && addr <= ROM_END) {
            return; // la ROM est en lecture seule
        }
        mem[addr] = (byte) value;
    }

    public void write16(int addr, int value) {
        write8(addr, (value >> 8) & 0xFF);
        write8(addr + 1, value & 0xFF);
    }

    /** Charge (assemble) un programme et remet le processeur et la memoire a zero. */
    public void load(String source) throws SimException {
        resetMachine();
        labels.clear();
        addrToLine.clear();
        callStack.clear();
        curLine = 0;
        stepsExecuted = 0;
        lastExecutedLine = -1;
        lastInstructionAddr = ROM_BASE;
        lastInstructionText = "";

        String[] rawLines = source == null ? new String[0] : source.split("\r?\n", -1);
        Line[] parsed = new Line[rawLines.length];
        Map<String, Integer> labelLines = new HashMap<>();
        List<Object[]> equDefs = new ArrayList<>();

        for (int i = 0; i < rawLines.length; i++) {
            Line ln = new Line();
            ln.no = i + 1;
            parsed[i] = ln;
            String text = stripComment(rawLines[i]).trim();
            if (text.isEmpty()) {
                continue;
            }
            Matcher em = EQU_PATTERN.matcher(text);
            if (em.matches()) {
                String name = em.group(1).toUpperCase(Locale.ROOT);
                for (Object[] d : equDefs) {
                    if (name.equals(d[0])) {
                        throw new SimException(ln.no, L.t("sim.dupLabel", name));
                    }
                }
                equDefs.add(new Object[]{name, em.group(2).trim(), ln.no});
                ln.hasLabel = true;
                ln.text = text;
                continue;
            }
            Matcher m = LABEL_PATTERN.matcher(text);
            if (m.matches()) {
                String name = m.group(1).toUpperCase(Locale.ROOT);
                if (labelLines.containsKey(name)) {
                    throw new SimException(ln.no, L.t("sim.dupLabel", name));
                }
                labelLines.put(name, i);
                ln.hasLabel = true;
                text = m.group(2).trim();
                if (text.isEmpty()) {
                    continue;
                }
            }
            parseStatement(ln, text);
        }
        lines = parsed;

        // ----- Resolution des constantes EQU (pseudo-instruction) -----
        Map<String, Integer> equ = new HashMap<>();
        boolean progress = true;
        while (progress && equ.size() < equDefs.size()) {
            progress = false;
            for (Object[] d : equDefs) {
                String name = (String) d[0];
                if (equ.containsKey(name)) {
                    continue;
                }
                String expr = (String) d[1];
                Integer val = null;
                try {
                    val = parseNumber(expr);
                } catch (NumberFormatException e) {
                    String up = expr.toUpperCase(Locale.ROOT);
                    if (equ.containsKey(up)) {
                        val = equ.get(up);
                    }
                }
                if (val != null) {
                    equ.put(name, val);
                    progress = true;
                }
            }
        }
        for (Object[] d : equDefs) {
            if (!equ.containsKey(d[0])) {
                throw new SimException((Integer) d[2], L.t("sim.unknownLabel", (String) d[1]));
            }
        }
        labels.putAll(equ);

        // ----- Passe 1 : adresses des etiquettes et des instructions -----
        int addr = ROM_BASE;
        for (int i = 0; i < lines.length; i++) {
            for (Map.Entry<String, Integer> e : labelLines.entrySet()) {
                if (e.getValue() == i) {
                    labels.put(e.getKey(), addr);
                }
            }
            Line ln = lines[i];
            if (ln.op == OP_NONE) {
                continue;
            }
            if (ln.op == OP_ORG) {
                ln.romAddr = ln.orgTarget;
                addr = ln.orgTarget;
                continue;
            }
            ln.romAddr = addr;
            if (ln.op != OP_DB) {
                addrToLine.put(addr, i);
            }
            ln.length = computeLength(ln);
            addr += ln.length;
            if (addr - 1 > ROM_END) {
                throw new SimException(ln.no, L.t("sim.romTooSmall"));
            }
        }

        // ----- Passe 2 : encodage des instructions dans la ROM -----
        for (Line ln : lines) {
            if (ln.op == OP_NONE || ln.op == OP_ORG) {
                continue;
            }
            byte[] code = encodeStatement(ln);
            if (code.length != ln.length) {
                throw new SimException(ln.no, L.t("sim.internal"));
            }
            for (int i = 0; i < code.length; i++) {
                mem[ln.romAddr + i] = code[i];
            }
            resolveControlFlow(ln);
        }

        // ----- Etat initial -----
        normalize();
        if (curLine >= lines.length) {
            status = Status.EMPTY;
            pc = ROM_BASE;
        } else {
            status = Status.READY;
            pc = lines[curLine].romAddr;
        }
    }

    /** Execute une instruction. Retourne true s'il reste des instructions a executer. */
    public boolean step() throws SimException {
        if (status == Status.ENDED) {
            return false;
        }
        if (status == Status.EMPTY) {
            normalize();
            if (curLine >= lines.length) {
                status = Status.ENDED;
                return false;
            }
            status = Status.READY;
        }
        normalize();
        if (curLine >= lines.length) {
            status = Status.ENDED;
            return false;
        }
        Line ln = lines[curLine];
        if (ln.op == OP_NONE) {
            curLine++;
            normalize();
            if (curLine >= lines.length) {
                status = Status.ENDED;
                return false;
            }
            pc = lines[curLine].romAddr;
            return step();
        }

        int lineIndex = curLine;
        lastExecutedLine = lineIndex;
        lastInstructionAddr = ln.romAddr;
        lastInstructionText = ln.text;
        if (ln.op != OP_ORG) {
            pc = ln.romAddr;
        }
        stepsExecuted++;

        int nextLine;
        boolean jumped = false;
        try {
            switch (ln.op) {
                case OP_LD: execLoad(ln); nextLine = lineIndex + 1; break;
                case OP_ST: execStore(ln); nextLine = lineIndex + 1; break;
                case OP_ADD: execAdd(ln); nextLine = lineIndex + 1; break;
                case OP_SUB: execSub(ln, false); nextLine = lineIndex + 1; break;
                case OP_CMP: execSub(ln, true); nextLine = lineIndex + 1; break;
                case OP_AND: execLogic(ln, true); nextLine = lineIndex + 1; break;
                case OP_OR: execLogic(ln, false); nextLine = lineIndex + 1; break;
                case OP_ADC: execAdc(ln); nextLine = lineIndex + 1; break;
                case OP_SBC: execSbc(ln); nextLine = lineIndex + 1; break;
                case OP_BIT: execBit(ln); nextLine = lineIndex + 1; break;
                case OP_EOR: execEor(ln); nextLine = lineIndex + 1; break;
                case OP_CLR: case OP_INC: case OP_DEC: case OP_ASL: case OP_ASR: case OP_LSR:
                case OP_NEG: case OP_COM: case OP_ROL: case OP_ROR: case OP_TST:
                    execRmw(ln); nextLine = lineIndex + 1; break;
                case OP_MUL: execMul(); nextLine = lineIndex + 1; break;
                case OP_ABX: x = (x + (b & 0xFF)) & 0xFFFF; nextLine = lineIndex + 1; break;
                case OP_TFR: execTfrExg(ln, false); nextLine = lineIndex + 1; break;
                case OP_EXG: execTfrExg(ln, true); nextLine = lineIndex + 1; break;
                case OP_PSH: execPush(ln, lineIndex); nextLine = lineIndex + 1; break;
                case OP_PUL: nextLine = execPull(ln, lineIndex); jumped = nextLine != lineIndex + 1; break;
                case OP_BRA: case OP_BSR:
                    if (ln.op == OP_BSR) {
                        pushWord(0, ln.romAddr + ln.length, 0); // pile systeme S
                        callStack.add(lineIndex + 1);
                    }
                    if (branchCondition(ln.cond)) {
                        nextLine = ln.targetLine;
                        jumped = true;
                    } else {
                        nextLine = lineIndex + 1;
                    }
                    break;
                case OP_JMP: {
                    int ea = effectiveAddress(ln.operand);
                    Integer t = addrToLine.get(ea);
                    if (t == null) {
                        throw new SimException(ln.no, L.t("sim.noInstrAt", ea));
                    }
                    nextLine = t;
                    jumped = true;
                    break;
                }
                case OP_JSR: {
                    int ea = effectiveAddress(ln.operand);
                    Integer t = addrToLine.get(ea);
                    if (t == null) {
                        throw new SimException(ln.no, L.t("sim.noInstrAt", ea));
                    }
                    pushWord(0, ln.romAddr + ln.length, 0); // pile systeme S
                    callStack.add(lineIndex + 1);
                    nextLine = t;
                    jumped = true;
                    break;
                }
                case OP_RTS: {
                    if (callStack.isEmpty()) {
                        throw new SimException(ln.no, L.t("sim.rtsNoCall"));
                    }
                    pullWord(0); // depile l'adresse de retour
                    nextLine = callStack.remove(callStack.size() - 1);
                    jumped = true;
                    break;
                }
                case OP_RTI: {
                    if (callStack.isEmpty()) {
                        throw new SimException(ln.no, L.t("sim.rtiNoCall"));
                    }
                    int cc = pullByte(0);
                    setCC(cc);
                    pullWord(0);
                    nextLine = callStack.remove(callStack.size() - 1);
                    jumped = true;
                    break;
                }
                case OP_ANDCC: {
                    if (ln.operand.kind != Operand.IMM) throw new SimException(ln.no, L.t("sim.andccImm"));
                    setCC(getCC() & ln.operand.imm);
                    nextLine = lineIndex + 1;
                    break;
                }
                case OP_ORCC: {
                    if (ln.operand.kind != Operand.IMM) throw new SimException(ln.no, L.t("sim.orccImm"));
                    setCC(getCC() | ln.operand.imm);
                    nextLine = lineIndex + 1;
                    break;
                }
                case OP_SEX:
                    a = (b & 0x80) != 0 ? 0xFF : 0x00;
                    nz16(getD());
                    fV = false;
                    nextLine = lineIndex + 1;
                    break;
                case OP_DAA:
                    execDaa();
                    nextLine = lineIndex + 1;
                    break;
                case OP_CWAI:
                    setCC(getCC() & (ln.operand.imm & 0xFF));
                    pc = ln.romAddr;
                    status = Status.ENDED;
                    return false;
                case OP_LEA: {
                    int ea = effectiveAddress(ln.operand);
                    setRegValue(ln.reg, ea);
                    fZ = (ea & 0xFFFF) == 0;
                    nextLine = lineIndex + 1;
                    break;
                }
                case OP_NOP:
                    nextLine = lineIndex + 1;
                    break;
                case OP_ORG:
                    nextLine = lineIndex + 1;
                    break;
                case OP_SWI:
                case OP_END:
                    pc = ln.romAddr;
                    status = Status.ENDED;
                    return false;
                default:
                    throw new SimException(ln.no, L.t("sim.notImplemented"));
            }
        } catch (SimException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new SimException(ln.no, L.t("sim.execError", e.getMessage()));
        }

        curLine = nextLine;
        if (!jumped) {
            normalize();
        }
        if (curLine >= lines.length) {
            pc = ln.romAddr + ln.length;
            status = Status.ENDED;
            return false;
        }
        if (lines[curLine].op == OP_NONE) {
            normalize();
            if (curLine >= lines.length) {
                status = Status.ENDED;
                return false;
            }
        }
        if (lines[curLine].op != OP_ORG) {
            pc = lines[curLine].romAddr;
        }
        return true;
    }

    /** Execute le programme jusqu'a END (ou jusqu'a maxSteps). Retourne le nombre d'instructions executees. */
    public int run(int maxSteps) throws SimException {
        int n = 0;
        while (status != Status.ENDED) {
            if (n >= maxSteps) {
                throw new SimException(0, L.t("sim.stepLimit", maxSteps));
            }
            step();
            n++;
        }
        return n;
    }

    // ==================================================================
    // Assemblage
    // ==================================================================

    private static String stripComment(String s) {
        int idx = s.indexOf(';');
        return idx >= 0 ? s.substring(0, idx) : s;
    }

    private static void parseStatement(Line ln, String text) throws SimException {
        String[] parts = text.trim().split("\\s+", 2);
        String mnem = parts[0].toUpperCase(Locale.ROOT);
        String operand = parts.length > 1 ? parts[1].trim() : "";
        ln.text = text.trim();

        // --- Instructions sans operateur ---
        switch (mnem) {
            case "NOP": ln.op = OP_NOP; requireNoOperand(ln, operand); return;
            case "SWI": ln.op = OP_SWI; requireNoOperand(ln, operand); return;
            case "MUL": ln.op = OP_MUL; requireNoOperand(ln, operand); return;
            case "ABX": ln.op = OP_ABX; requireNoOperand(ln, operand); return;
            case "RTS": ln.op = OP_RTS; requireNoOperand(ln, operand); return;
            case "RTI": ln.op = OP_RTI; requireNoOperand(ln, operand); return;
            case "SEX": ln.op = OP_SEX; requireNoOperand(ln, operand); return;
            case "DAA": ln.op = OP_DAA; requireNoOperand(ln, operand); return;
            case "END": ln.op = OP_END; return;
            default: break;
        }

        if (mnem.equals("DB")) {
            ln.op = OP_DB;
            ln.dataBytes = parseDataBytes(ln, operand);
            return;
        }

        if (mnem.equals("CWAI")) {
            ln.op = OP_CWAI;
            Operand o = parseOperand(ln, operand, true);
            if (o.kind != Operand.IMM) throw new SimException(ln.no, L.t("sim.imm8"));
            if (o.symbol == null && o.imm > 0xFF) throw new SimException(ln.no, L.t("sim.imm8"));
            ln.operand = o;
            return;
        }

        if (mnem.equals("ORG")) {
            if (operand.isEmpty()) throw new SimException(ln.no, L.t("sim.orgNeedsAddr"));
            int v;
            try {
                v = parseNumber(operand);
            } catch (NumberFormatException e) {
                throw new SimException(ln.no, L.t("sim.orgBadAddr", operand));
            }
            if (v >= ROM_BASE && v <= ROM_END) {
                ln.orgTarget = v;
            } else if (v >= ROM_ALIAS_BASE && v <= ROM_ALIAS_BASE + ROM_SIZE - 1) {
                ln.orgTarget = ROM_BASE + (v - ROM_ALIAS_BASE);
            } else {
                throw new SimException(ln.no, L.t("sim.orgOut", v));
            }
            ln.op = OP_ORG;
            return;
        }

        if (mnem.equals("ANDCC") || mnem.equals("ORCC")) {
            ln.op = mnem.equals("ANDCC") ? OP_ANDCC : OP_ORCC;
            Operand o = parseOperand(ln, operand, true);
            if (o.kind != Operand.IMM) throw new SimException(ln.no, L.t(mnem.equals("ANDCC") ? "sim.andccImm" : "sim.orccImm"));
            if (o.imm > 0xFF) throw new SimException(ln.no, L.t("sim.imm8"));
            ln.operand = o;
            return;
        }

        if (mnem.equals("TFR") || mnem.equals("EXG")) {
            ln.op = mnem.equals("TFR") ? OP_TFR : OP_EXG;
            String[] regs = operand.toUpperCase(Locale.ROOT).split("\\s*,\\s*|\\s+");
            if (regs.length != 2) throw new SimException(ln.no, L.t("sim.tfrTwoRegs", mnem));
            char r1 = parseTfrReg(ln, regs[0]);
            char r2 = parseTfrReg(ln, regs[1]);
            ln.tfrSrc = r1;
            ln.tfrDst = r2;
            return;
        }

        if (mnem.equals("JMP") || mnem.equals("JSR")) {
            ln.op = mnem.equals("JMP") ? OP_JMP : OP_JSR;
            ln.operand = parseOperand(ln, operand, false);
            return;
        }

        if (mnem.equals("LEAX") || mnem.equals("LEAY") || mnem.equals("LEAS") || mnem.equals("LEAU")) {
            ln.op = OP_LEA;
            ln.reg = mnem.substring(3);
            ln.operand = parseOperand(ln, operand, false);
            if (ln.operand.kind != Operand.IDX) {
                throw new SimException(ln.no, L.t("sim.leaIndexed", mnem));
            }
            return;
        }

        Integer cond = BRANCH_NAMES.get(mnem);
        if (cond != null) {
            ln.op = (cond == C_BSR) ? OP_BSR : OP_BRA;
            ln.cond = cond;
            if (operand.isEmpty()) throw new SimException(ln.no, L.t("sim.branchNeedsTarget", mnem));
            if (IDENT_PATTERN.matcher(operand).matches()) {
                ln.targetSymbol = operand.toUpperCase(Locale.ROOT);
            } else {
                try {
                    ln.targetValue = parseNumber(operand);
                } catch (NumberFormatException e) {
                    throw new SimException(ln.no, L.t("sim.badBranchTarget", operand));
                }
            }
            return;
        }

        if (mnem.startsWith("PSH") || mnem.startsWith("PUL")) {
            boolean push = mnem.startsWith("PSH");
            String suffix = mnem.substring(3);
            if (!suffix.equals("S") && !suffix.equals("U")) {
                throw new SimException(ln.no, L.t("sim.unknownMnemonic", mnem));
            }
            ln.op = push ? OP_PSH : OP_PUL;
            ln.reg = suffix;
            ln.pushMask = parsePushMask(ln, operand, suffix.equals("S"));
            return;
        }

        // --- Instructions avec registre final (LDA, ADDB, CLRA, ...) ---
        if (mnem.startsWith("LD") && mnem.length() == 3) {
            char r = mnem.charAt(2);
            requireReg(ln, r, "ABDX YSU");
            ln.op = OP_LD;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }
        if (mnem.startsWith("ST") && mnem.length() == 3) {
            char r = mnem.charAt(2);
            requireReg(ln, r, "ABDX YSU");
            ln.op = OP_ST;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, false);
            return;
        }
        if (mnem.startsWith("ADD") && mnem.length() == 4) {
            char r = mnem.charAt(3);
            requireReg(ln, r, "ABD");
            ln.op = OP_ADD;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }
        if (mnem.startsWith("SUB") && mnem.length() == 4) {
            char r = mnem.charAt(3);
            requireReg(ln, r, "ABD");
            ln.op = OP_SUB;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }
        if (mnem.startsWith("CMP") && mnem.length() == 4) {
            char r = mnem.charAt(3);
            requireReg(ln, r, "ABDX YSU");
            ln.op = OP_CMP;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }
        if ((mnem.startsWith("AND") || mnem.startsWith("OR")) && mnem.length() == 4) {
            char r = mnem.charAt(mnem.length() - 1);
            requireReg(ln, r, "AB");
            ln.op = mnem.startsWith("AND") ? OP_AND : OP_OR;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }
        if ((mnem.startsWith("ADC") || mnem.startsWith("SBC")) && mnem.length() == 4) {
            char r = mnem.charAt(3);
            requireReg(ln, r, "AB");
            ln.op = mnem.startsWith("ADC") ? OP_ADC : OP_SBC;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }
        if ((mnem.startsWith("BIT") || mnem.startsWith("EOR")) && mnem.length() == 4) {
            char r = mnem.charAt(3);
            requireReg(ln, r, "AB");
            ln.op = mnem.startsWith("BIT") ? OP_BIT : OP_EOR;
            ln.reg = String.valueOf(r);
            ln.operand = parseOperand(ln, operand, true);
            validateImmediate(ln);
            return;
        }

        // --- Instructions unaire (CLR/INC/DEC/ASL/ASR/NEG/COM/ROL/ROR + A/B) ---
        String base = null;
        String regSuffix = "";
        for (String name : RMW_MEM.keySet()) {
            if (mnem.equals(name)) {
                base = name;
                regSuffix = "";
                break;
            }
            if (mnem.equals(name + "A") || mnem.equals(name + "B")) {
                base = name;
                regSuffix = mnem.substring(name.length());
                break;
            }
        }
        if (base != null) {
            ln.reg = regSuffix;
            ln.op = rmwOp(base);
            if (regSuffix.isEmpty()) {
                ln.operand = parseOperand(ln, operand, false);
                if (ln.operand.kind == Operand.IMM) {
                    throw new SimException(ln.no, L.t("sim.noImmAllowed", mnem));
                }
            } else {
                requireNoOperand(ln, operand);
            }
            return;
        }

        throw new SimException(ln.no, L.t("sim.unknownMnemonic", mnem));
    }

    private static int rmwOp(String name) {
        switch (name) {
            case "CLR": return OP_CLR;
            case "INC": return OP_INC;
            case "DEC": return OP_DEC;
            case "ASL": case "LSL": return OP_ASL;
            case "ASR": return OP_ASR;
            case "LSR": return OP_LSR;
            case "TST": return OP_TST;
            case "NEG": return OP_NEG;
            case "COM": return OP_COM;
            case "ROL": return OP_ROL;
            case "ROR": return OP_ROR;
            default: throw new IllegalArgumentException(name);
        }
    }

    private static void requireNoOperand(Line ln, String operand) throws SimException {
        if (!operand.isEmpty()) {
            throw new SimException(ln.no, L.t("sim.unexpectedOperand", operand));
        }
    }

    private static void requireReg(Line ln, char r, String allowed) throws SimException {
        if (allowed.indexOf(r) < 0) {
            throw new SimException(ln.no, L.t("sim.regUnsupported", r));
        }
    }

    private static char parseTfrReg(Line ln, String s) throws SimException {
        switch (s) {
            case "A": case "B": case "D": case "X": case "Y": case "U": case "S":
                return s.charAt(0);
            case "PC": return 'p';
            case "CC": return 'c';
            case "DP": return 'd';
            default:
                throw new SimException(ln.no, L.t("sim.tfrRegInvalid", s));
        }
    }

    private static int parsePushMask(Line ln, String operand, boolean systemStack) throws SimException {
        if (operand == null || operand.trim().isEmpty()) {
            throw new SimException(ln.no, L.t("sim.pushList"));
        }
        int mask = 0;
        String[] regs = operand.toUpperCase(Locale.ROOT).split("[,\\s]+");
        for (String r : regs) {
            switch (r) {
                case "CC": mask |= 0x01; break;
                case "A": mask |= 0x02; break;
                case "B": mask |= 0x04; break;
                case "DP": mask |= 0x08; break;
                case "X": mask |= 0x10; break;
                case "Y": mask |= 0x20; break;
                case "PC": mask |= 0x80; break;
                case "U":
                    if (systemStack) mask |= 0x40;
                    else throw new SimException(ln.no, L.t("sim.pushuNoU"));
                    break;
                case "S":
                    if (!systemStack) mask |= 0x40;
                    else throw new SimException(ln.no, L.t("sim.pushsNoS"));
                    break;
                default:
                    throw new SimException(ln.no, L.t("sim.badRegInList", r));
            }
        }
        return mask;
    }

    private static int parseNumber(String raw) {
        String s = raw.trim();
        boolean neg = false;
        if (s.startsWith("-")) {
            neg = true;
            s = s.substring(1).trim();
        } else if (s.startsWith("+")) {
            s = s.substring(1).trim();
        }
        int v;
        if (s.startsWith("$")) {
            v = Integer.parseInt(s.substring(1), 16);
        } else if (s.length() > 1 && (s.startsWith("0x") || s.startsWith("0X"))) {
            v = Integer.parseInt(s.substring(2), 16);
        } else if (s.startsWith("%")) {
            v = Integer.parseInt(s.substring(1), 2);
        } else {
            v = Integer.parseInt(s, 10);
        }
        return neg ? -v : v;
    }

    /** Analyse la liste de valeurs de la pseudo-instruction DB (octets, caracteres ou chaines). */
    private static int[] parseDataBytes(Line ln, String operand) throws SimException {
        if (operand == null || operand.trim().isEmpty()) {
            throw new SimException(ln.no, L.t("sim.missingOperand"));
        }
        List<Integer> vals = new ArrayList<>();
        String s = operand.trim();
        int i = 0;
        while (i < s.length()) {
            while (i < s.length() && (s.charAt(i) == ',' || Character.isWhitespace(s.charAt(i)))) {
                i++;
            }
            if (i >= s.length()) {
                break;
            }
            char c = s.charAt(i);
            if (c == '"' || c == '\'') {
                char quote = c;
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < s.length() && s.charAt(i) != quote) {
                    if (s.charAt(i) == '\\' && i + 1 < s.length()) {
                        i++;
                        char e = s.charAt(i);
                        switch (e) {
                            case 'n': sb.append('\n'); break;
                            case 'r': sb.append('\r'); break;
                            case 't': sb.append('\t'); break;
                            case '0': sb.append('\0'); break;
                            default: sb.append(e);
                        }
                    } else {
                        sb.append(s.charAt(i));
                    }
                    i++;
                }
                if (i >= s.length() || s.charAt(i) != quote) {
                    throw new SimException(ln.no, L.t("sim.badOperand", s));
                }
                i++;
                for (int k = 0; k < sb.length(); k++) {
                    vals.add((int) sb.charAt(k) & 0xFF);
                }
            } else {
                int start = i;
                while (i < s.length() && s.charAt(i) != ',' && !Character.isWhitespace(s.charAt(i))) {
                    i++;
                }
                String tok = s.substring(start, i);
                int v;
                try {
                    v = parseNumber(tok);
                } catch (NumberFormatException e) {
                    throw new SimException(ln.no, L.t("sim.badOperand", tok));
                }
                if (v < -128 || v > 255) {
                    throw new SimException(ln.no, L.t("sim.badOperand", tok));
                }
                vals.add(v & 0xFF);
            }
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
            if (i < s.length() && s.charAt(i) != ',') {
                throw new SimException(ln.no, L.t("sim.badOperand", s));
            }
        }
        if (vals.isEmpty()) {
            throw new SimException(ln.no, L.t("sim.missingOperand"));
        }
        int[] out = new int[vals.size()];
        for (int k = 0; k < out.length; k++) {
            out[k] = vals.get(k);
        }
        return out;
    }

    private static Operand parseOperand(Line ln, String raw, boolean allowImm) throws SimException {
        if (raw == null) {
            throw new SimException(ln.no, L.t("sim.missingOperand"));
        }
        String s = raw.trim();
        if (s.isEmpty()) {
            throw new SimException(ln.no, L.t("sim.missingOperand"));
        }
        Operand o = new Operand();

        if (s.startsWith("#")) {
            if (!allowImm) {
                throw new SimException(ln.no, L.t("sim.immNotAllowed"));
            }
            String inner = s.substring(1).trim();
            if (IDENT_PATTERN.matcher(inner).matches()) {
                o.kind = Operand.IMM;
                o.symbol = inner.toUpperCase(Locale.ROOT);
                return o;
            }
            int v;
            try {
                v = parseNumber(inner);
            } catch (NumberFormatException e) {
                throw new SimException(ln.no, L.t("sim.badImm", s));
            }
            if (v < 0 || v > 0xFFFF) {
                throw new SimException(ln.no, L.t("sim.immOut", s));
            }
            o.kind = Operand.IMM;
            o.imm = v;
            return o;
        }

        if (s.startsWith("[")) {
            if (!s.endsWith("]")) {
                throw new SimException(ln.no, L.t("sim.missingBracket", s));
            }
            String inner = s.substring(1, s.length() - 1).trim();
            if (inner.startsWith("$") && inner.indexOf(',') < 0) {
                try {
                    int v = parseNumber(inner);
                    if (v < 0 || v > 0xFFFF) throw new NumberFormatException();
                    o.kind = Operand.EXT_IND;
                    o.value = v;
                    return o;
                } catch (NumberFormatException e) {
                    throw new SimException(ln.no, L.t("sim.badIndirect", s));
                }
            }
            return parseIndexed(ln, inner, true);
        }

        if (s.indexOf(',') >= 0) {
            return parseIndexed(ln, s, false);
        }

        if (s.startsWith("$") || Character.isDigit(s.charAt(0))) {
            String hexPart = s.startsWith("$") ? s.substring(1) : s;
            boolean hex = s.startsWith("$") || hexPart.matches(".*[A-Fa-f].*");
            if (!hexPart.isEmpty() && hexPart.matches("[0-9A-Fa-f]+")) {
                if (s.startsWith("$") && hexPart.length() <= 2) {
                    o.kind = Operand.DIR;
                    o.value = Integer.parseInt(hexPart, 16);
                    return o;
                }
                if (s.startsWith("$")) {
                    if (hexPart.length() > 4) throw new SimException(ln.no, L.t("sim.addrTooBig", s));
                    o.kind = Operand.EXT;
                    o.value = Integer.parseInt(hexPart, 16);
                    return o;
                }
            }
            int v;
            try {
                v = parseNumber(s);
            } catch (NumberFormatException e) {
                throw new SimException(ln.no, L.t("sim.badOperand", s));
            }
            if (v < 0 || v > 0xFFFF) {
                throw new SimException(ln.no, L.t("sim.addrTooBig", s));
            }
            o.kind = Operand.EXT;
            o.value = v;
            return o;
        }

        if (IDENT_PATTERN.matcher(s).matches()) {
            o.kind = Operand.EXT;
            o.symbol = s.toUpperCase(Locale.ROOT);
            return o;
        }

        throw new SimException(ln.no, L.t("sim.badOperand", s));
    }

    private static Operand parseIndexed(Line ln, String raw, boolean indirect) throws SimException {
        Operand o = new Operand();
        o.kind = Operand.IDX;
        o.indirect = indirect;
        int comma = raw.lastIndexOf(',');
        if (comma < 0) {
            throw new SimException(ln.no, L.t("sim.badIndexed", raw));
        }
        String left = raw.substring(0, comma).trim();
        String right = raw.substring(comma + 1).trim().toUpperCase(Locale.ROOT);
        if (right.startsWith("--")) {
            o.idxMode = 4;
            right = right.substring(2).trim();
        } else if (right.startsWith("-")) {
            o.idxMode = 3;
            right = right.substring(1).trim();
        } else if (right.endsWith("++")) {
            o.idxMode = 2;
            right = right.substring(0, right.length() - 2).trim();
        } else if (right.endsWith("+")) {
            o.idxMode = 1;
            right = right.substring(0, right.length() - 1).trim();
        } else {
            o.idxMode = 0;
        }
        switch (right) {
            case "X": o.idxReg = 0; break;
            case "Y": o.idxReg = 1; break;
            case "U": o.idxReg = 2; break;
            case "S": o.idxReg = 3; break;
            default:
                throw new SimException(ln.no, L.t("sim.badIdxReg", raw));
        }
        if (o.idxMode != 0 && !left.isEmpty()) {
            throw new SimException(ln.no, L.t("sim.incWithOffset", raw));
        }
        if (left.isEmpty()) {
            o.idxOffset = 0;
        } else if (left.equalsIgnoreCase("A")) {
            o.idxAcc = 'A';
        } else if (left.equalsIgnoreCase("B")) {
            o.idxAcc = 'B';
        } else if (left.equalsIgnoreCase("D")) {
            o.idxAcc = 'D';
        } else {
            try {
                int off = parseNumber(left);
                if (off < -32768 || off > 0xFFFF) {
                    throw new SimException(ln.no, L.t("sim.badIndexOffset", raw));
                }
                o.idxOffset = off;
            } catch (NumberFormatException e) {
                throw new SimException(ln.no, L.t("sim.badIndexOffset", raw));
            }
        }
        return o;
    }

    private static boolean isWordReg(String reg) {
        return reg.equals("D") || reg.equals("X") || reg.equals("Y") || reg.equals("S") || reg.equals("U");
    }

    private static void validateImmediate(Line ln) throws SimException {
        if (ln.operand != null && ln.operand.kind == Operand.IMM && ln.operand.symbol == null) {
            int max = isWordReg(ln.reg) ? 0xFFFF : 0xFF;
            if (ln.operand.imm > max) {
                throw new SimException(ln.no, L.t("sim.immTooBig", ln.text, ln.operand.imm, max));
            }
        }
    }

    // ------------------------- Encodage -------------------------------

    private static byte[] concat(byte[]... parts) {
        int total = 0;
        for (byte[] p : parts) {
            if (p != null) total += p.length;
        }
        byte[] out = new byte[total];
        int pos = 0;
        for (byte[] p : parts) {
            if (p != null) {
                System.arraycopy(p, 0, out, pos, p.length);
                pos += p.length;
            }
        }
        return out;
    }

    private static byte[] bytes(int... v) {
        byte[] out = new byte[v.length];
        for (int i = 0; i < v.length; i++) out[i] = (byte) v[i];
        return out;
    }

    private static int[] opsFor(Line ln) {
        switch (ln.op) {
            case OP_LD: return findOps("LD" + ln.reg);
            case OP_ST: return findOps("ST" + ln.reg);
            case OP_ADD: return findOps("ADD" + ln.reg);
            case OP_SUB: return findOps("SUB" + ln.reg);
            case OP_CMP: return findOps("CMP" + ln.reg);
            case OP_AND: return findOps("AND" + ln.reg);
            case OP_OR: return findOps("OR" + ln.reg);
            case OP_ADC: return findOps("ADC" + ln.reg);
            case OP_SBC: return findOps("SBC" + ln.reg);
            case OP_BIT: return findOps("BIT" + ln.reg);
            case OP_EOR: return findOps("EOR" + ln.reg);
            case OP_JMP: return findOps("JMP");
            case OP_JSR: return findOps("JSR");
            case OP_LEA: return new int[]{0x30};
            default: throw new IllegalArgumentException("opsFor " + ln.op);
        }
    }

    private static int[] findOps(String key) {
        int[][] t = OPS.get(key);
        if (t == null) throw new IllegalArgumentException("Opcode inconnu : " + key);
        return t[0]; // appele seulement pour verifier l'existence
    }

    private static int[] opcodeFor(Line ln, int modeIndex) {
        int[][] t = OPS.get(opKey(ln));
        if (t == null) throw new IllegalArgumentException("Opcode inconnu");
        return t[modeIndex];
    }

    private static String opKey(Line ln) {
        switch (ln.op) {
            case OP_LD: return "LD" + ln.reg;
            case OP_ST: return "ST" + ln.reg;
            case OP_ADD: return "ADD" + ln.reg;
            case OP_SUB: return "SUB" + ln.reg;
            case OP_CMP: return "CMP" + ln.reg;
            case OP_AND: return "AND" + ln.reg;
            case OP_OR: return "OR" + ln.reg;
            case OP_ADC: return "ADC" + ln.reg;
            case OP_SBC: return "SBC" + ln.reg;
            case OP_BIT: return "BIT" + ln.reg;
            case OP_EOR: return "EOR" + ln.reg;
            case OP_JMP: return "JMP";
            case OP_JSR: return "JSR";
            case OP_LEA: return "LEA";
            default: throw new IllegalArgumentException();
        }
    }

    private static int computeLength(Line ln) throws SimException {
        switch (ln.op) {
            case OP_LD: case OP_ST: case OP_ADD: case OP_SUB: case OP_CMP:
            case OP_AND: case OP_OR: case OP_ADC: case OP_SBC: case OP_BIT: case OP_EOR:
            case OP_JMP: case OP_JSR: {
                Operand o = ln.operand;
                boolean word = isWordReg(ln.reg);
                switch (o.kind) {
                    case Operand.IMM: return opcodeFor(ln, 0).length + (word ? 2 : 1);
                    case Operand.DIR: return opcodeFor(ln, 1).length + 1;
                    case Operand.EXT: return opcodeFor(ln, 2).length + 2;
                    case Operand.EXT_IND: return opcodeFor(ln, 3).length + 3;
                    case Operand.IDX: return opcodeFor(ln, 3).length + encodeIndexed(o).length;
                    default: throw new SimException(ln.no, L.t("sim.badAddrMode"));
                }
            }
            case OP_CLR: case OP_INC: case OP_DEC: case OP_ASL: case OP_ASR:
            case OP_NEG: case OP_COM: case OP_ROL: case OP_ROR: case OP_TST: case OP_LSR: {
                if (!ln.reg.isEmpty()) {
                    return 1;
                }
                Operand o = ln.operand;
                switch (o.kind) {
                    case Operand.DIR: return 2;
                    case Operand.EXT: return 3;
                    case Operand.EXT_IND: return 4;
                    case Operand.IDX: return 1 + encodeIndexed(o).length;
                    default: throw new SimException(ln.no, L.t("sim.badAddrMode"));
                }
            }
            case OP_TFR: case OP_EXG: case OP_PSH: case OP_PUL: case OP_BRA: case OP_BSR:
                return 2;
            case OP_ANDCC: case OP_ORCC: case OP_CWAI: return 2;
            case OP_LEA:
                return 1 + encodeIndexed(ln.operand).length;
            case OP_DB:
                return ln.dataBytes.length;
            case OP_MUL: case OP_ABX: case OP_SWI: case OP_NOP: case OP_END:
            case OP_SEX: case OP_RTS: case OP_RTI: case OP_DAA:
                return 1;
            default:
                throw new SimException(ln.no, L.t("sim.notImplemented"));
        }
    }

    private void resolveImmediate(Line ln) throws SimException {
        Operand o = ln.operand;
        if (o == null || o.kind != Operand.IMM || o.symbol == null) {
            return;
        }
        Integer v = labels.get(o.symbol);
        if (v == null) {
            throw new SimException(ln.no, L.t("sim.unknownLabel", o.symbol));
        }
        int max;
        if (ln.op == OP_CWAI || ln.op == OP_ANDCC || ln.op == OP_ORCC) {
            max = 0xFF;
        } else {
            max = isWordReg(ln.reg) ? 0xFFFF : 0xFF;
        }
        if (v < 0 || v > max) {
            throw new SimException(ln.no, L.t("sim.immTooBig", ln.text, v, max));
        }
        o.imm = v;
        o.symbol = null;
    }

    private byte[] encodeStatement(Line ln) throws SimException {
        resolveImmediate(ln);
        switch (ln.op) {
            case OP_LD: case OP_ST: case OP_ADD: case OP_SUB: case OP_CMP:
            case OP_AND: case OP_OR: case OP_ADC: case OP_SBC: case OP_BIT: case OP_EOR:
            case OP_JMP: case OP_JSR:
                return encodeMemory(ln);
            case OP_CLR: case OP_INC: case OP_DEC: case OP_ASL: case OP_ASR:
            case OP_NEG: case OP_COM: case OP_ROL: case OP_ROR: case OP_TST: case OP_LSR: {
                String name = ln.text.split("\\s+")[0].toUpperCase(Locale.ROOT);
                String base = name.endsWith("A") || name.endsWith("B") ? name.substring(0, name.length() - 1) : name;
                if (name.equals("LSL")) base = "ASL";
                if (name.equals("LSLA") || name.equals("LSLB")) base = "ASL";
                if (!ln.reg.isEmpty()) {
                    int idx = ln.reg.equals("A") ? 0 : 1;
                    return bytes(RMW_REG.get(base)[idx][0]);
                }
                return encodeRmwMemory(ln);
            }
            case OP_TFR:
                return bytes(0x1F, (regCode(ln.tfrSrc) << 4) | regCode(ln.tfrDst));
            case OP_EXG:
                return bytes(0x1E, (regCode(ln.tfrSrc) << 4) | regCode(ln.tfrDst));
            case OP_PSH:
                return bytes(ln.reg.equals("S") ? 0x34 : 0x36, ln.pushMask);
            case OP_PUL:
                return bytes(ln.reg.equals("S") ? 0x35 : 0x37, ln.pushMask);
            case OP_BRA: case OP_BSR: {
                int opcode = ln.op == OP_BSR ? 0x8D : BRANCH_OPCODES[ln.cond];
                int target = resolveBranchTarget(ln);
                int disp = target - (ln.romAddr + 2);
                if (disp < -128 || disp > 127) {
                    throw new SimException(ln.no, L.t("sim.branchRange", disp));
                }
                return bytes(opcode, disp & 0xFF);
            }
            case OP_ANDCC: return bytes(0x1C, ln.operand.imm);
            case OP_ORCC: return bytes(0x1A, ln.operand.imm);
            case OP_CWAI: return bytes(0x3C, ln.operand.imm);
            case OP_LEA: {
                int base = ln.reg.equals("X") ? 0x30 : ln.reg.equals("Y") ? 0x31 : ln.reg.equals("S") ? 0x32 : 0x33;
                return concat(bytes(base), encodeIndexed(ln.operand));
            }
            case OP_DB: {
                byte[] out = new byte[ln.dataBytes.length];
                for (int i = 0; i < out.length; i++) out[i] = (byte) ln.dataBytes[i];
                return out;
            }
            case OP_MUL: return bytes(0x3D);
            case OP_ABX: return bytes(0x3A);
            case OP_SWI: return bytes(0x3F);
            case OP_NOP: return bytes(0x12);
            case OP_END: return bytes(0x3F);
            case OP_SEX: return bytes(0x1D);
            case OP_DAA: return bytes(0x19);
            case OP_RTS: return bytes(0x39);
            case OP_RTI: return bytes(0x3B);
            default:
                throw new SimException(ln.no, L.t("sim.notEncodable"));
        }
    }

    private int resolveBranchTarget(Line ln) throws SimException {
        int target;
        if (ln.targetSymbol != null) {
            Integer t = labels.get(ln.targetSymbol);
            if (t == null) {
                throw new SimException(ln.no, L.t("sim.unknownLabel", ln.targetSymbol));
            }
            target = t;
        } else {
            target = ln.targetValue;
        }
        ln.targetValue = target;
        return target;
    }

    private static String rmwBaseName(int op) {
        switch (op) {
            case OP_CLR: return "CLR";
            case OP_INC: return "INC";
            case OP_DEC: return "DEC";
            case OP_ASL: return "ASL";
            case OP_ASR: return "ASR";
            case OP_LSR: return "LSR";
            case OP_TST: return "TST";
            case OP_NEG: return "NEG";
            case OP_COM: return "COM";
            case OP_ROL: return "ROL";
            case OP_ROR: return "ROR";
            default: throw new IllegalArgumentException("rmw " + op);
        }
    }

    private byte[] encodeRmwMemory(Line ln) throws SimException {
        Operand o = ln.operand;
        int[][] all = RMW_MEM.get(rmwBaseName(ln.op));
        byte[] dirOps = bytes(all[0]);
        byte[] extOps = bytes(all[1]);
        byte[] idxOps = bytes(all[2]);
        switch (o.kind) {
            case Operand.DIR:
                return concat(dirOps, bytes(o.value & 0xFF));
            case Operand.EXT: {
                if (o.symbol != null) {
                    Integer a = labels.get(o.symbol);
                    if (a == null) throw new SimException(ln.no, L.t("sim.unknownLabel", o.symbol));
                    o.value = a;
                }
                return concat(extOps, bytes((o.value >> 8) & 0xFF, o.value & 0xFF));
            }
            case Operand.EXT_IND:
                return concat(idxOps, bytes(0x9F, (o.value >> 8) & 0xFF, o.value & 0xFF));
            case Operand.IDX:
                return concat(idxOps, encodeIndexed(o));
            default:
                throw new SimException(ln.no, L.t("sim.badAddrModeFor", ln.text));
        }
    }

    private byte[] encodeMemory(Line ln) throws SimException {
        Operand o = ln.operand;
        byte[][] table = new byte[4][];
        int[][] all = OPS.get(opKey(ln));
        for (int i = 0; i < 4; i++) {
            table[i] = bytes(all[i]);
        }
        boolean word = isWordReg(ln.reg);
        switch (o.kind) {
            case Operand.IMM:
                return concat(table[0], word ? bytes((o.imm >> 8) & 0xFF, o.imm & 0xFF) : bytes(o.imm & 0xFF));
            case Operand.DIR:
                return concat(table[1], bytes(o.value & 0xFF));
            case Operand.EXT: {
                if (o.symbol != null) {
                    Integer a = labels.get(o.symbol);
                    if (a == null) throw new SimException(ln.no, L.t("sim.unknownLabel", o.symbol));
                    o.value = a;
                }
                return concat(table[2], bytes((o.value >> 8) & 0xFF, o.value & 0xFF));
            }
            case Operand.EXT_IND:
                return concat(table[3], bytes(0x9F, (o.value >> 8) & 0xFF, o.value & 0xFF));
            case Operand.IDX:
                return concat(table[3], encodeIndexed(o));
            default:
                throw new SimException(ln.no, L.t("sim.badAddrMode"));
        }
    }

    private static byte[] encodeIndexed(Operand o) {
        int regBits = o.idxReg << 5;
        int ind = o.indirect ? 0x10 : 0;
        if (o.idxAcc != 0) {
            int mode = o.idxAcc == 'A' ? 0x06 : (o.idxAcc == 'B' ? 0x05 : 0x0B);
            return bytes(0x80 | ind | regBits | mode);
        }
        switch (o.idxMode) {
            case 1: return bytes(0x80 | ind | regBits | 0x00); // R+
            case 2: return bytes(0x80 | ind | regBits | 0x01); // R++
            case 3: return bytes(0x80 | ind | regBits | 0x02); // -R
            case 4: return bytes(0x80 | ind | regBits | 0x03); // --R
            default: break;
        }
        int off = o.idxOffset;
        if (off == 0) {
            return bytes(0x80 | ind | regBits | 0x04);
        }
        if (!o.indirect && off >= -16 && off <= 15) {
            return bytes(regBits | (off & 0x1F));
        }
        if (off >= -128 && off <= 127) {
            return bytes(0x80 | ind | regBits | 0x08, off);
        }
        return bytes(0x80 | ind | regBits | 0x09, (off >> 8) & 0xFF, off & 0xFF);
    }

    private static int regCode(char r) {
        switch (r) {
            case 'D': return 0;
            case 'X': return 1;
            case 'Y': return 2;
            case 'U': return 3;
            case 'S': return 4;
            case 'p': return 5; // PC
            case 'A': return 8;
            case 'B': return 9;
            case 'c': return 10; // CC
            case 'd': return 11; // DP
            default: throw new IllegalArgumentException("Registre: " + r);
        }
    }

    private void resolveControlFlow(Line ln) throws SimException {
        if (ln.op == OP_BRA || ln.op == OP_BSR) {
            int target = resolveBranchTarget(ln);
            Integer t = addrToLine.get(target);
            if (t == null) {
                throw new SimException(ln.no, L.t("sim.noInstrAt", target));
            }
            ln.targetLine = t;
        } else if (ln.op == OP_JMP) {
            if (ln.operand.kind == Operand.EXT || ln.operand.kind == Operand.DIR) {
                int ea = ln.operand.kind == Operand.DIR ? ln.operand.value : ln.operand.value;
                if (ln.operand.kind == Operand.EXT) {
                    Integer t = addrToLine.get(ea);
                    if (t == null) {
                        throw new SimException(ln.no, L.t("sim.noInstrAt", ea));
                    }
                    ln.targetLine = t;
                }
            }
        } else if (ln.op == OP_JSR) {
            if (ln.operand.kind == Operand.EXT) {
                Integer t = addrToLine.get(ln.operand.value);
                if (t == null) {
                    throw new SimException(ln.no, L.t("sim.noInstrAt", ln.operand.value));
                }
                ln.targetLine = t;
            }
        }
    }

    // ==================================================================
    // Execution
    // ==================================================================

    private void resetMachine() {
        a = b = x = y = s = u = dp = 0;
        pc = ROM_BASE;
        fE = fF = fH = fI = fN = fV = fC = false;
        fZ = true;
        callStack.clear();
        Arrays.fill(mem, (byte) 0);
        for (int i = ROM_BASE; i <= ROM_END; i++) {
            mem[i] = (byte) 0xFF;
        }
    }

    private void normalize() {
        while (curLine < lines.length
                && (lines[curLine].op == OP_NONE || lines[curLine].op == OP_ORG || lines[curLine].op == OP_DB)) {
            curLine++;
        }
    }

    private int getRegValue(String reg) {
        switch (reg) {
            case "A": return a & 0xFF;
            case "B": return b & 0xFF;
            case "D": return getD();
            case "X": return x & 0xFFFF;
            case "Y": return y & 0xFFFF;
            case "S": return s & 0xFFFF;
            case "U": return u & 0xFFFF;
            default: throw new IllegalArgumentException(reg);
        }
    }

    private void setRegValue(String reg, int v) {
        switch (reg) {
            case "A": a = v & 0xFF; break;
            case "B": b = v & 0xFF; break;
            case "D": a = (v >> 8) & 0xFF; b = v & 0xFF; break;
            case "X": x = v & 0xFFFF; break;
            case "Y": y = v & 0xFFFF; break;
            case "S": s = v & 0xFFFF; break;
            case "U": u = v & 0xFFFF; break;
            default: throw new IllegalArgumentException(reg);
        }
    }

    private int effectiveAddress(Operand o) throws SimException {
        switch (o.kind) {
            case Operand.DIR:
                return ((dp & 0xFF) << 8) | (o.value & 0xFF);
            case Operand.EXT:
                return o.value & 0xFFFF;
            case Operand.EXT_IND:
                return read16(o.value & 0xFFFF);
            case Operand.IDX: {
                int base = getIdxReg(o.idxReg);
                if (o.idxMode == 3) { // -R
                    base = (base - 1) & 0xFFFF;
                    setIdxReg(o.idxReg, base);
                } else if (o.idxMode == 4) { // --R
                    base = (base - 2) & 0xFFFF;
                    setIdxReg(o.idxReg, base);
                }
                int off = o.idxOffset;
                if (o.idxAcc == 'A') off = a & 0xFF;
                else if (o.idxAcc == 'B') off = b & 0xFF;
                else if (o.idxAcc == 'D') off = (short) getD();
                int ea = (base + off) & 0xFFFF;
                if (o.indirect) {
                    ea = read16(ea);
                }
                if (o.idxMode == 1) { // R+
                    setIdxReg(o.idxReg, (getIdxReg(o.idxReg) + 1) & 0xFFFF);
                } else if (o.idxMode == 2) { // R++
                    setIdxReg(o.idxReg, (getIdxReg(o.idxReg) + 2) & 0xFFFF);
                }
                return ea;
            }
            default:
                throw new SimException(0, L.t("sim.noAddrForMode"));
        }
    }

    private int getIdxReg(int r) {
        switch (r) {
            case 0: return x & 0xFFFF;
            case 1: return y & 0xFFFF;
            case 2: return u & 0xFFFF;
            default: return s & 0xFFFF;
        }
    }

    private void setIdxReg(int r, int v) {
        v &= 0xFFFF;
        switch (r) {
            case 0: x = v; break;
            case 1: y = v; break;
            case 2: u = v; break;
            default: s = v; break;
        }
    }

    private int readOperand(Operand o, boolean word) throws SimException {
        if (o.kind == Operand.IMM) {
            return word ? (o.imm & 0xFFFF) : (o.imm & 0xFF);
        }
        int ea = effectiveAddress(o);
        return word ? read16(ea) : read8(ea);
    }

    private void writeOperand(Operand o, int value, boolean word) throws SimException {
        int ea = effectiveAddress(o);
        if (word) write16(ea, value);
        else write8(ea, value & 0xFF);
    }

    private void execLoad(Line ln) throws SimException {
        boolean word = isWordReg(ln.reg);
        int v = readOperand(ln.operand, word);
        setRegValue(ln.reg, word ? v & 0xFFFF : v & 0xFF);
        if (word) nz16(v); else nz8(v);
        fV = false;
    }

    private void execStore(Line ln) throws SimException {
        boolean word = isWordReg(ln.reg);
        int v = getRegValue(ln.reg);
        writeOperand(ln.operand, v, word);
        if (word) nz16(v); else nz8(v);
        fV = false;
    }

    private void execAdd(Line ln) throws SimException {
        boolean word = isWordReg(ln.reg);
        int regVal = getRegValue(ln.reg);
        int v = readOperand(ln.operand, word);
        if (word) {
            int r = (regVal + v) & 0xFFFF;
            fC = regVal + v > 0xFFFF;
            fV = (((~(regVal ^ v)) & (regVal ^ r)) & 0x8000) != 0;
            nz16(r);
            setRegValue(ln.reg, r);
        } else {
            regVal &= 0xFF;
            v &= 0xFF;
            int r = (regVal + v) & 0xFF;
            fC = regVal + v > 0xFF;
            fH = ((regVal & 0x0F) + (v & 0x0F)) > 0x0F;
            fV = (((~(regVal ^ v)) & (regVal ^ r)) & 0x80) != 0;
            nz8(r);
            setRegValue(ln.reg, r);
        }
    }

    private void execSub(Line ln, boolean compareOnly) throws SimException {
        boolean word = isWordReg(ln.reg);
        int regVal = getRegValue(ln.reg);
        int v = readOperand(ln.operand, word);
        int r;
        if (word) {
            regVal &= 0xFFFF;
            v &= 0xFFFF;
            r = (regVal - v) & 0xFFFF;
            fC = regVal < v;
            fV = (((regVal ^ v) & (regVal ^ r)) & 0x8000) != 0;
            nz16(r);
        } else {
            regVal &= 0xFF;
            v &= 0xFF;
            r = (regVal - v) & 0xFF;
            fC = regVal < v;
            fV = (((regVal ^ v) & (regVal ^ r)) & 0x80) != 0;
            nz8(r);
        }
        if (!compareOnly) {
            setRegValue(ln.reg, r);
        }
    }

    private void execLogic(Line ln, boolean and) throws SimException {
        int regVal = getRegValue(ln.reg) & 0xFF;
        int v = readOperand(ln.operand, false) & 0xFF;
        int r = and ? (regVal & v) : (regVal | v);
        setRegValue(ln.reg, r);
        nz8(r);
        fV = false;
    }

    private void execAdc(Line ln) throws SimException {
        int regVal = getRegValue(ln.reg) & 0xFF;
        int v = readOperand(ln.operand, false) & 0xFF;
        int carryIn = fC ? 1 : 0;
        int sum = regVal + v + carryIn;
        int r = sum & 0xFF;
        fC = sum > 0xFF;
        fH = ((regVal & 0x0F) + (v & 0x0F) + carryIn) > 0x0F;
        fV = (((~(regVal ^ v)) & (regVal ^ r)) & 0x80) != 0;
        nz8(r);
        setRegValue(ln.reg, r);
    }

    private void execSbc(Line ln) throws SimException {
        int regVal = getRegValue(ln.reg) & 0xFF;
        int v = readOperand(ln.operand, false) & 0xFF;
        int carryIn = fC ? 1 : 0;
        int diff = regVal - v - carryIn;
        int r = diff & 0xFF;
        fC = diff < 0;
        fV = (((regVal ^ v) & (regVal ^ r)) & 0x80) != 0;
        nz8(r);
        setRegValue(ln.reg, r);
    }

    private void execBit(Line ln) throws SimException {
        int regVal = getRegValue(ln.reg) & 0xFF;
        int v = readOperand(ln.operand, false) & 0xFF;
        nz8(regVal & v);
        fV = false;
    }

    private void execEor(Line ln) throws SimException {
        int regVal = getRegValue(ln.reg) & 0xFF;
        int v = readOperand(ln.operand, false) & 0xFF;
        int r = regVal ^ v;
        setRegValue(ln.reg, r);
        nz8(r);
        fV = false;
    }

    /** DAA : ajustement decimal de l'accumulateur A (apres une addition BCD). */
    private void execDaa() {
        int corr = 0;
        int hi = a & 0xF0;
        int lo = a & 0x0F;
        if (lo > 0x09 || fH) {
            corr |= 0x06;
        }
        if (hi > 0x80 && lo > 0x09) {
            corr |= 0x60;
        }
        if (hi > 0x90 || fC) {
            corr |= 0x60;
        }
        int r = a + corr;
        int newCarry = (r & 0x100) != 0 ? 1 : 0;
        int carryFlag = (fC || (hi > 0x90) || (hi > 0x80 && lo > 0x09)) ? 1 : 0;
        a = r & 0xFF;
        fC = newCarry != 0 || carryFlag != 0;
        nz8(a);
        fV = false;
    }

    private void execRmw(Line ln) throws SimException {
        boolean memOp = ln.reg.isEmpty();
        int old;
        int ea = -1;
        if (memOp) {
            ea = effectiveAddress(ln.operand);
            old = read8(ea);
        } else {
            old = getRegValue(ln.reg) & 0xFF;
        }
        int result;
        switch (ln.op) {
            case OP_CLR:
                result = 0;
                fN = false;
                fZ = true;
                fV = false;
                fC = false;
                break;
            case OP_NEG: {
                result = (-old) & 0xFF;
                fC = old != 0;
                fV = old == 0x80;
                nz8(result);
                break;
            }
            case OP_COM:
                result = (~old) & 0xFF;
                nz8(result);
                fV = false;
                fC = true;
                break;
            case OP_INC: {
                result = (old + 1) & 0xFF;
                fV = old == 0x7F;
                nz8(result);
                break;
            }
            case OP_DEC: {
                result = (old - 1) & 0xFF;
                fV = old == 0x80;
                nz8(result);
                break;
            }
            case OP_ASL: {
                fC = (old & 0x80) != 0;
                result = (old << 1) & 0xFF;
                nz8(result);
                fV = fN ^ fC;
                break;
            }
            case OP_ASR: {
                fC = (old & 0x01) != 0;
                result = (old >> 1) | (old & 0x80);
                nz8(result);
                fV = fN ^ fC;
                break;
            }
            case OP_LSR: {
                fC = (old & 0x01) != 0;
                result = old >>> 1;
                nz8(result);
                fV = fN ^ fC;
                break;
            }
            case OP_TST:
                result = old;
                nz8(old);
                fV = false;
                fC = false;
                break;
            case OP_ROL: {
                int carryIn = fC ? 1 : 0;
                fC = (old & 0x80) != 0;
                result = ((old << 1) | carryIn) & 0xFF;
                nz8(result);
                fV = fN ^ fC;
                break;
            }
            case OP_ROR: {
                int carryIn = fC ? 0x80 : 0;
                fC = (old & 0x01) != 0;
                result = (old >> 1) | carryIn;
                nz8(result);
                fV = fN ^ fC;
                break;
            }
            default:
                throw new SimException(ln.no, L.t("sim.rmwUnsupported"));
        }
        if (memOp) write8(ea, result);
        else setRegValue(ln.reg, result);
    }

    private void execMul() {
        int result = (a & 0xFF) * (b & 0xFF);
        a = (result >> 8) & 0xFF;
        b = result & 0xFF;
        fZ = result == 0;
        fC = (result & 0x80) != 0;
    }

    private int getTfrValue(char r) {
        switch (r) {
            case 'A': return a & 0xFF;
            case 'B': return b & 0xFF;
            case 'D': return getD();
            case 'X': return x & 0xFFFF;
            case 'Y': return y & 0xFFFF;
            case 'U': return u & 0xFFFF;
            case 'S': return s & 0xFFFF;
            case 'p': return pc & 0xFFFF;         // PC
            case 'c': return getCC();             // CC
            case 'd': return dp & 0xFF;           // DP
            default: throw new IllegalArgumentException();
        }
    }

    private void setTfrValue(char r, int v) {
        switch (r) {
            case 'A': a = v & 0xFF; break;
            case 'B': b = v & 0xFF; break;
            case 'D': a = (v >> 8) & 0xFF; b = v & 0xFF; break;
            case 'X': x = v & 0xFFFF; break;
            case 'Y': y = v & 0xFFFF; break;
            case 'U': u = v & 0xFFFF; break;
            case 'S': s = v & 0xFFFF; break;
            case 'p': break; // PC non modifiable directement ici
            case 'c': setCC(v & 0xFF); break;
            case 'd': dp = v & 0xFF; break;
            default: throw new IllegalArgumentException();
        }
    }

    private void execTfrExg(Line ln, boolean exchange) {
        int v1 = getTfrValue(ln.tfrSrc);
        if (exchange) {
            int v2 = getTfrValue(ln.tfrDst);
            setTfrValue(ln.tfrSrc, v2 & maskFor(ln.tfrSrc));
            setTfrValue(ln.tfrDst, v1 & maskFor(ln.tfrDst));
        } else {
            setTfrValue(ln.tfrDst, v1 & maskFor(ln.tfrDst));
        }
    }

    private static int maskFor(char r) {
        return (r == 'A' || r == 'B' || r == 'c' || r == 'd') ? 0xFF : 0xFFFF;
    }

    private void pushByte(int selector, int value) {
        if (selector == 0) { // S
            s = (s - 1) & 0xFFFF;
            write8(s, value);
        } else { // U
            u = (u - 1) & 0xFFFF;
            write8(u, value);
        }
    }

    private void pushWord(int selector, int value, int unused) {
        pushByte(selector, value & 0xFF);
        pushByte(selector, (value >> 8) & 0xFF);
    }

    private int pullByte(int selector) {
        int v;
        if (selector == 0) {
            v = read8(s);
            s = (s + 1) & 0xFFFF;
        } else {
            v = read8(u);
            u = (u + 1) & 0xFFFF;
        }
        return v;
    }

    private int pullWord(int selector) {
        int hi = pullByte(selector);
        int lo = pullByte(selector);
        return (hi << 8) | lo;
    }

    private void execPush(Line ln, int lineIndex) {
        int sel = ln.reg.equals("S") ? 0 : 1; // 0 = S, 1 = U
        int mask = ln.pushMask;
        if ((mask & 0x80) != 0) { // PC
            pushWord(sel, lines[lineIndex].romAddr + lines[lineIndex].length, 0);
        }
        if ((mask & 0x40) != 0) { // U (PSHS) ou S (PSHU)
            pushWord(sel, ln.reg.equals("S") ? u : s, 0);
        }
        if ((mask & 0x20) != 0) pushWord(sel, y, 0);
        if ((mask & 0x10) != 0) pushWord(sel, x, 0);
        if ((mask & 0x08) != 0) pushByte(sel, dp);
        if ((mask & 0x04) != 0) pushByte(sel, b);
        if ((mask & 0x02) != 0) pushByte(sel, a);
        if ((mask & 0x01) != 0) pushByte(sel, getCC());
    }

    private int execPull(Line ln, int lineIndex) throws SimException {
        int sel = ln.reg.equals("S") ? 0 : 1;
        int mask = ln.pushMask;
        boolean pcPulled = false;
        int newPc = 0;
        if ((mask & 0x01) != 0) setCC(pullByte(sel));
        if ((mask & 0x02) != 0) a = pullByte(sel);
        if ((mask & 0x04) != 0) b = pullByte(sel);
        if ((mask & 0x08) != 0) dp = pullByte(sel);
        if ((mask & 0x10) != 0) x = pullWord(sel);
        if ((mask & 0x20) != 0) y = pullWord(sel);
        if ((mask & 0x40) != 0) {
            int v = pullWord(sel);
            if (ln.reg.equals("S")) u = v; else s = v;
        }
        if ((mask & 0x80) != 0) {
            newPc = pullWord(sel);
            pcPulled = true;
        }
        if (pcPulled) {
            Integer t = addrToLine.get(newPc);
            if (t == null) {
                throw new SimException(ln.no, L.t("sim.pulPcBad", newPc));
            }
            return t;
        }
        return lineIndex + 1;
    }

    private boolean branchCondition(int cond) {
        switch (cond) {
            case C_BRA: case C_BSR: return true;
            case C_BCC: return !fC;
            case C_BCS: return fC;
            case C_BEQ: return fZ;
            case C_BNE: return !fZ;
            case C_BGE: return fN == fV;
            case C_BLT: return fN != fV;
            case C_BGT: return !fZ && (fN == fV);
            case C_BLE: return fZ || (fN != fV);
            case C_BHI: return !fC && !fZ;
            case C_BLS: return fC || fZ;
            case C_BMI: return fN;
            case C_BPL: return !fN;
            case C_BVC: return !fV;
            case C_BVS: return fV;
            case C_BRN: return false;
            default: return false;
        }
    }

    private void nz8(int v) {
        v &= 0xFF;
        fN = (v & 0x80) != 0;
        fZ = v == 0;
    }

    private void nz16(int v) {
        v &= 0xFFFF;
        fN = (v & 0x8000) != 0;
        fZ = v == 0;
    }
}
