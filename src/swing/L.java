package swing;

import java.awt.ComponentOrientation;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Internationalisation de l'application : Francais (FR), English (EN), العربية (AR).
 */
public final class L {

    public enum Lang {
        FR, EN, AR
    }

    private static final Map<String, String[]> M = new HashMap<>();
    private static Lang current = detectDefault();

    private L() {
    }

    private static void s(String key, String fr, String en, String ar) {
        M.put(key, new String[]{fr, en, ar});
    }

    private static Lang detectDefault() {
        String l = Locale.getDefault().getLanguage();
        if ("fr".equals(l)) {
            return Lang.FR;
        }
        if ("ar".equals(l)) {
            return Lang.AR;
        }
        return Lang.EN;
    }

    public static Lang getLang() {
        return current;
    }

    public static void setLang(Lang lang) {
        current = lang;
    }

    public static boolean isRtl() {
        return current == Lang.AR;
    }

    public static ComponentOrientation orientation() {
        return isRtl() ? ComponentOrientation.RIGHT_TO_LEFT : ComponentOrientation.LEFT_TO_RIGHT;
    }

    /** Traduit une cle dans la langue courante. */
    public static String t(String key, Object... args) {
        String[] tr = M.get(key);
        if (tr == null) {
            return key;
        }
        String s = tr[current.ordinal()];
        return args.length == 0 ? s : String.format(s, args);
    }

    static {
        // --- Erreurs generales / simulateur ---
        s("err.line", "Ligne %s : %s", "Line %s: %s", "السطر %s: %s");
        s("sim.dupLabel", "Étiquette en double : %s", "Duplicate label: %s", "تسمية مكررة: %s");
        s("sim.romTooSmall", "Programme trop grand pour la ROM ($1400-$17FF)",
                "Program too large for ROM ($1400-$17FF)", "البرنامج أكبر من حجم ذاكرة ROM ($1400-$17FF)");
        s("sim.internal", "Erreur interne d'assemblage", "Internal assembly error", "خطأ داخلي في التجميع");
        s("sim.noInstrAt", "Aucune instruction à l'adresse $%04X", "No instruction at address $%04X",
                "لا توجد تعليمة في العنوان $%04X");
        s("sim.rtsNoCall", "RTS sans appel de sous-programme (pile vide)",
                "RTS without subroutine call (empty stack)", "RTS بدون استدعاء روتين فرعي (المكدس فارغ)");
        s("sim.rtiNoCall", "RTI sans appel de sous-programme (pile vide)",
                "RTI without subroutine call (empty stack)", "RTI بدون استدعاء روتين فرعي (المكدس فارغ)");
        s("sim.andccImm", "ANDCC exige un immédiat #$xx", "ANDCC requires an immediate #$xx",
                "ANDCC تتطلب قيمة فورية #$xx");
        s("sim.orccImm", "ORCC exige un immédiat #$xx", "ORCC requires an immediate #$xx",
                "ORCC تتطلب قيمة فورية #$xx");
        s("sim.notImplemented", "Instruction non implémentée", "Instruction not implemented", "تعليمة غير منفذة");
        s("sim.execError", "Erreur d'exécution : %s", "Execution error: %s", "خطأ في التنفيذ: %s");
        s("sim.stepLimit", "Limite d'exécution atteinte (%s instructions) - boucle infinie ?",
                "Execution limit reached (%s instructions) - infinite loop?",
                "تم بلوغ حد التنفيذ (%s تعليمة) - حلقة لا نهائية؟");
        s("sim.orgNeedsAddr", "ORG exige une adresse", "ORG requires an address", "ORG تتطلب عنوانًا");
        s("sim.orgBadAddr", "Adresse ORG invalide : %s", "Invalid ORG address: %s", "عنوان ORG غير صالح: %s");
        s("sim.orgOut", "ORG hors ROM : $%04X (attendu $1400-$17FF ou $B000-$B3FF)",
                "ORG outside ROM: $%04X (expected $1400-$17FF or $B000-$B3FF)",
                "ORG خارج ROM: $%04X (المتوقع $1400-$17FF أو $B000-$B3FF)");
        s("sim.imm8", "Immédiat 8 bits attendu", "8-bit immediate expected", "مطلوبة قيمة فورية من 8 بتات");
        s("sim.tfrTwoRegs", "%s attend deux registres (ex: TFR A,B)",
                "%s expects two registers (e.g. TFR A,B)", "%s تتطلب سجلين (مثال: TFR A,B)");
        s("sim.leaIndexed", "%s exige un mode indexé (ex: LEAX 1,X)",
                "%s requires indexed mode (e.g. LEAX 1,X)", "%s تتطلب وضع عنونة مفهرسًا (مثال: LEAX 1,X)");
        s("sim.branchNeedsTarget", "%s exige une étiquette cible", "%s requires a target label",
                "%s تتطلب تسمية هدف");
        s("sim.badBranchTarget", "Cible de branchement invalide : %s", "Invalid branch target: %s",
                "هدف قفز غير صالح: %s");
        s("sim.unknownMnemonic", "Mnémonique inconnu : %s", "Unknown mnemonic: %s", "رمز تعليمي غير معروف: %s");
        s("sim.noImmAllowed", "%s n'accepte pas de mode immédiat", "%s does not accept immediate mode",
                "%s لا تقبل الوضع الفوري");
        s("sim.unexpectedOperand", "Opérande inattendu : %s", "Unexpected operand: %s", "معامل غير متوقع: %s");
        s("sim.regUnsupported", "Registre non pris en charge : %s", "Unsupported register: %s", "سجل غير مدعوم: %s");
        s("sim.tfrRegInvalid", "Registre TFR/EXG invalide : %s", "Invalid TFR/EXG register: %s",
                "سجل TFR/EXG غير صالح: %s");
        s("sim.pushList", "Liste de registres attendue (ex: A,B,X)", "Register list expected (e.g. A,B,X)",
                "مطلوبة قائمة سجلات (مثال: A,B,X)");
        s("sim.pushuNoU", "PSHU/PULU ne peut pas utiliser U dans la liste",
                "PSHU/PULU cannot use U in the list", "لا يمكن لـ PSHU/PULU استخدام U في القائمة");
        s("sim.pushsNoS", "PSHS/PULS ne peut pas utiliser S dans la liste",
                "PSHS/PULS cannot use S in the list", "لا يمكن لـ PSHS/PULS استخدام S في القائمة");
        s("sim.badRegInList", "Registre invalide dans la liste : %s", "Invalid register in list: %s",
                "سجل غير صالح في القائمة: %s");
        s("sim.missingOperand", "Opérande manquant", "Missing operand", "معامل مفقود");
        s("sim.immNotAllowed", "Mode immédiat non autorisé ici", "Immediate mode not allowed here",
                "الوضع الفوري غير مسموح هنا");
        s("sim.badImm", "Valeur immédiate invalide : %s", "Invalid immediate value: %s",
                "قيمة فورية غير صالحة: %s");
        s("sim.immOut", "Valeur immédiate hors limites : %s", "Immediate value out of range: %s",
                "قيمة فورية خارج الحدود: %s");
        s("sim.missingBracket", "Crochet fermant manquant : %s", "Missing closing bracket: %s",
                "قوس إغلاق مفقود: %s");
        s("sim.badIndirect", "Adresse indirecte invalide : %s", "Invalid indirect address: %s",
                "عنوان غير مباشر غير صالح: %s");
        s("sim.addrTooBig", "Adresse trop grande : %s", "Address too large: %s", "العنوان كبير جدًا: %s");
        s("sim.badOperand", "Opérande invalide : %s", "Invalid operand: %s", "معامل غير صالح: %s");
        s("sim.badIndexed", "Adressage indexé invalide : %s", "Invalid indexed addressing: %s",
                "عنونة مفهرسة غير صالحة: %s");
        s("sim.badIdxReg", "Registre d'index invalide : %s", "Invalid index register: %s",
                "سجل فهرسة غير صالح: %s");
        s("sim.incWithOffset", "Déplacement incompatible avec l'incrémentation : %s",
                "Offset incompatible with increment/decrement: %s",
                "إزاحة غير متوافقة مع الزيادة/النقصان: %s");
        s("sim.badIndexOffset", "Déplacement indexé invalide : %s", "Invalid indexed offset: %s",
                "إزاحة مفهرسة غير صالحة: %s");
        s("sim.immTooBig", "Immédiat trop grand pour %s : $%X (max $%X)",
                "Immediate too large for %s: $%X (max $%X)",
                "القيمة الفورية كبيرة جدًا لـ %s: $%X (الحد الأقصى $%X)");
        s("sim.branchRange", "Branchement hors de portée (%s octets)", "Branch out of range (%s bytes)",
                "القفز خارج النطاق (%s بايت)");
        s("sim.unknownLabel", "Étiquette inconnue : %s", "Unknown label: %s", "تسمية غير معروفة: %s");
        s("sim.badAddrMode", "Mode d'adressage invalide", "Invalid addressing mode", "وضع عنونة غير صالح");
        s("sim.badAddrModeFor", "Mode d'adressage invalide pour %s", "Invalid addressing mode for %s",
                "وضع عنونة غير صالح لـ %s");
        s("sim.notEncodable", "Instruction non encodable", "Instruction cannot be encoded",
                "تعليمة غير قابلة للترميز");
        s("sim.rmwUnsupported", "Instruction RMW non supportée", "Unsupported RMW instruction",
                "تعليمة RMW غير مدعومة");
        s("sim.noAddrForMode", "Pas d'adresse pour ce mode", "No address for this mode",
                "لا يوجد عنوان لهذا الوضع");
        s("sim.pulPcBad", "Aucune instruction à l'adresse $%04X (PUL PC)",
                "No instruction at address $%04X (PUL PC)", "لا توجد تعليمة في العنوان $%04X (PUL PC)");
        s("sim.noExec", "Aucune instruction exécutable dans le programme",
                "No executable instruction in the program",
                "لا توجد تعليمة قابلة للتنفيذ في البرنامج");

        // --- Interface ---
        s("app.subtitle", "Simulateur Motorola 6809 - MOTO-ROLA 6809",
                "Motorola 6809 Simulator - MOTO-ROLA 6809", "محاكي Motorola 6809 - MOTO-ROLA 6809");
        s("menu.editor", "Editeur", "Editor", "المحرر");
        s("menu.view", "Affichage", "View", "العرض");
        s("menu.program", "Programme", "Program", "البرنامج");
        s("menu.ram", "RAM", "RAM", "RAM");
        s("menu.rom", "ROM", "ROM", "ROM");
        s("menu.cpu", "Architecture interne", "Internal architecture", "البنية الداخلية");
        s("menu.language", "Langue", "Language", "اللغة");
        s("lang.fr", "Français", "French", "الفرنسية");
        s("lang.en", "English", "English", "الإنجليزية");
        s("lang.ar", "العربية", "Arabic", "العربية");

        s("ed.title", "EDITEUR", "EDITOR", "المحرر");
        s("ed.run", "Executer", "Run", "تشغيل");
        s("ed.step", "Pas a Pas", "Step", "خطوة بخطوة");
        s("ed.new", "Nouveau", "New", "جديد");
        s("ed.needProgram", "Écrivez d'abord un programme dans l'éditeur.",
                "Write a program in the editor first.", "اكتب برنامجًا في المحرر أولًا.");
        s("ed.done", "Terminé : %s instruction(s)", "Finished: %s instruction(s)", "انتهى: %s تعليمة");
        s("ed.stepStatus", "Pas-à-pas : PC = %s", "Step: PC = %s", "خطوة بخطوة: PC = %s");
        s("ed.errorStatus", "Erreur - programme réinitialisé", "Error - program reset",
                "خطأ - تمت إعادة تهيئة البرنامج");
        s("ed.newStatus", "Nouveau programme", "New program", "برنامج جديد");
        s("ed.ready", "Prêt", "Ready", "جاهز");
        s("ed.errorTitle", "Erreur", "Error", "خطأ");
        s("ed.unexpected", "Erreur inattendue : %s", "Unexpected error: %s", "خطأ غير متوقع: %s");

        s("cpu.title", "ARCHITECTURE INTERNE DU 6809", "INTERNAL ARCHITECTURE OF THE 6809",
                "البنية الداخلية للمعالج 6809");
        s("prog.title", "Programme", "Program", "البرنامج");
        s("mem.address", "Address", "Address", "العنوان");
        s("mem.data", "Data", "Data", "البيانات");
    }
}
