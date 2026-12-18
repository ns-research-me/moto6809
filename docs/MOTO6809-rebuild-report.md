# MOTO6809 — Rebuild & License Investigation Report

**Date:** 18 December 2026
**Prepared by:** Nibal Sleem (author of the rebuilt version)
**Subject:** Original project MOTO6809 (Motorola 6809 simulator) — license findings, code audit, rebuilt working version, and permission request

---

## 1. Executive summary

- The original **MOTO6809** is a university project (module A.O, Modern University for Business and Science — MUBS, Lebanon), credited to **Bilal Zineddine, Riadi Yahia, Achraf Sehlaoui, Nizar Senbati and Yasmine Hamdani**, supervised by **Mr. Hicham Benalla**.
- Public copies exist on GitHub (`BilalZineddine/MOTO6809`, `SEHLAOUI-ACHRAF/Moto6809`, `NizarSenbati/simulateur-moto-6809`) and as `MOTO6809-main.zip` on Google Drive.
- **License check:** no `LICENSE`, `COPYING` or `NOTICE` file exists in the Drive archive or in either GitHub repository; GitHub's `/license` API returns `404 Not Found` for both repositories; the README files contain no license statement. Under default copyright law this means **all rights are reserved by the authors**.
- **Original code status:** the sources compile with JDK 21 (`-encoding UTF-8`), but the simulator fails at runtime on basic programs. Verified failures include: every program containing `ORG` opens an error dialog; `ASLA`/`ASLB` crash with `StringIndexOutOfBoundsException` on small values; `INCB`/`DECB` modify register A instead of B; the stack (`PSHS`/`PULS`) is unusable; `END` with a trailing space crashes; labels combined with an instruction on the same line are skipped. Many additional logic errors were found by code inspection (wrong opcodes, wrong flags, wrong branch conditions, etc.).
- **Rebuilt version:** a new UI-independent engine (`Simulator.java`, two-pass assembler + 6809 interpreter) was written from scratch, the Swing interface was rebuilt around the original windows/buttons, and all bugs were fixed. English and Arabic were added (with French kept), 70 automated core checks + 5 example programs + localization + GUI tests all pass, and the application is packaged as a Windows installer `.exe`, a portable `.exe` folder, a runnable `.jar` and a self-contained zip with a bundled Java 21 runtime.
- **Request:** permission from the authors to publish/redistribute the rebuilt version with full credit, and their preference for a license (MIT suggested).

---

## 2. Sources examined

| Source | Details | Checked |
|---|---|---|
| Google Drive archive | `MOTO6809-main.zip`, file ID `1X_fdrLo1TOk5ggDr57MMwUqWCvsw2BE9`, in "Download" folder, 4,191,492 bytes | Yes (downloaded and extracted) |
| GitHub repo 1 | `https://github.com/BilalZineddine/MOTO6809` — "Motorolla Microprocessor simulator", Java, created 2024-02-11, pushed 2024-02-11 | API + files |
| GitHub repo 2 | `https://github.com/SEHLAOUI-ACHRAF/Moto6809` — "Simulateur de Microprocesseur Moto6809", Java, created 2024-03-01 | API + files |
| GitHub repo 3 | `https://github.com/NizarSenbati/simulateur-moto-6809` — created 2024-02-11 (same course project) | API |
| GitHub license API | `/repos/BilalZineddine/MOTO6809/license` -> 404, `/repos/SEHLAOUI-ACHRAF/Moto6809/license` -> 404 | Yes |
| Author GitHub profiles | BilalZineddine, SEHLAOUI-ACHRAF, NizarSenbati, RDYAHYA, yasminehamdani1 | Yes (public data) |

### Contents of the original archive

```
MOTO6809-main/
  README.md                     (authors + supervisor, 239 bytes)
  Rapport du projet.pdf         (24 pages, 3.2 MB)
  Representation du projet.pdf  (16 slides, 1.0 MB)
  MOTOProject/
    src/swing/  ArchitecteInterne.java, Editeur.java, Menu.java, Programme.java, RAM.java, ROM.java
    bin/swing/  compiled .class files of the above
    UPanle.png, Block.PNG, microPr.png
```

README credits: Bilal Zineddine, Riadi Yahia, Sehlaoui Achraf, Senbati Nizar, Hamdani Yasmine — supervised by Mr. Hicham Benalla. No license section.

---

## 3. License findings

| Source | LICENSE / COPYING / NOTICE file | GitHub license metadata | License mentioned in README |
|---|---|---|---|
| Drive `MOTO6809-main.zip` | None | n/a | No |
| `BilalZineddine/MOTO6809` | None | None (API 404) | No |
| `SEHLAOUI-ACHRAF/Moto6809` | None | None (API 404) | No |
| `NizarSenbati/simulateur-moto-6809` | not checked in detail (own copy) | None reported | — |

**Conclusion:** no explicit license = default copyright = **all rights reserved** by the original authors. Local/educational use is fine, but public posting/redistribution of the original code or of a derivative (such as the rebuilt version, which reuses the original UI structure, images and reports) should be done with the authors' permission. A written OK (email/message), ideally accompanied by adding a `LICENSE` file to the repositories, is enough.

---

## 4. Authors and public contact channels (found from public data)

| Author | Public email | Other public channels |
|---|---|---|
| Bilal Zineddine (owner `BilalZineddine/MOTO6809`) | `bilalzin990@gmail.com` (GitHub profile README + commits) | GitHub: https://github.com/BilalZineddine · LinkedIn: https://www.linkedin.com/in/bilal-zineddine-936062204 · Issues: https://github.com/BilalZineddine/MOTO6809/issues |
| Achraf Sehlaoui (owner `SEHLAOUI-ACHRAF/Moto6809`) | `sehlaoui.achraf@gmail.com` (profile README); `sehlaoui.work@gmail.com` (commits) | LinkedIn: https://www.linkedin.com/in/achraf-sehlaoui/ · Behance: https://www.behance.net/achrafsehlaoui · Issues: https://github.com/SEHLAOUI-ACHRAF/Moto6809/issues |
| Nizar Senbati | `nizarsenbati@gmail.com` (profile README + commits) | GitHub: https://github.com/NizarSenbati · LinkedIn: https://www.linkedin.com/in/senbati-nizar · project copy: https://github.com/NizarSenbati/simulateur-moto-6809 |
| Yahia Riadi | no public email (GitHub noreply only) | GitHub: https://github.com/RDYAHYA (name RIADI_YAHIA) |
| Yasmine Hamdani | no public email (GitHub noreply only) | GitHub: https://github.com/yasminehamdani1 (name HAMDANI YASMINE) |
| Mr. Hicham Benalla (supervisor) | no public email found | Via MUBS: https://www.mubs.edu.lb/en/about/campuses.aspx — phones listed: +961 25 601 801 / 667 / 469, +961 1 390 190 / 395 195 / 380 780, mobile/WhatsApp +961 70 611 222 / +961 70 611 333 |

Note: commit metadata only exposes GitHub `users.noreply.github.com` addresses for Yahia and Yasmine; GitHub is the reliable channel for them.

---

## 5. Original code audit

### 5.1 Runtime behaviour (verified by running the original classes with JDK 21)

| Scenario | Test program | Observed result in original |
|---|---|---|
| Simple program with ORG | `ORG $1400` / `LDA #$05` / `ADDA #$03` / `STA $0010` / `END` | Error dialog "Votre programme comporte des erreurs." opens from `instr_org` (called from `instr_or`). Execution continues only after dismissing the dialog; A=$08 and RAM[$10]=$08 afterwards because `idrom` stays 0. |
| ORG origin calculation | `instr_or` passes address without `$` (`mots[1].substring(1,5)`), then `instr_org` strips one more char (`adresse.substring(1)`) | `$1400` becomes `"400"` = 1024; `1024 - 5120 = -4096` -> invalid -> error dialog every time. |
| Simple program without ORG | `LDA #$05` / `ADDA #$03` / `STA $0010` / `END` | Works (A=$08, RAM[$10]=$08) |
| ASLA on small value | `LDA #$01` / `ASLA` / `END` | `StringIndexOutOfBoundsException: Range [-1, 0) out of bounds for length 2` in `instr_asl`; error dialog + reset. |
| INCB | `LDB #$05` / `INCB` / `END` | A=$06, B=$05 -> `INCB` increments A instead of B. |
| Stack | `LDS #$0400` / `LDA #$AB` / `PSHS A` / `PULS A` / `END` | Stack broken: `PSHS` with S=0 uses index -1; `PULS` reads row 1024 of a 1024-row table (`ArrayIndexOutOfBoundsException`). |
| END with trailing space | `... / END ` (trailing blank) | `ArrayIndexOutOfBoundsException: Index 3 out of bounds for length 3` in `TraiteLanguageAsmblr` because the loop only stops at exact `"END"`. |
| Label + instruction on same line | `loop: ADDD #$0003` | Line is treated as label-only (`last char == ':'` check on first token) and the instruction is skipped; instructions must be on a separate line. `goto_etiquette` also only handles single-digit line numbers. |
| Console noise | multiple cases | `javax.swing.text.BadLocationException: No such line` printed from `Programme.highlightLine` (line index out of range). |

### 5.2 Logic bugs found by code inspection

- **`Programme.clearTextArea()`** calls itself recursively -> StackOverflowError.
- **Indexed store** (`Editeur.java` ~line 876): `tmp_adr = +tmp_dep;` instead of `tmp_adr += tmp_dep;` (base register lost). Lines ~807-809 add the base register twice and call `RAM.setData(adresse, valreg)` with the address string as data and register value as row index.
- **AND/OR on B**: `instr_or` / `instr_and` read register A into `valB` and write the result back to A (wrong register).
- **ADD**: immediate mode on D sets the operand instead of the result (`setD(val4)`); wrong opcodes in several paths (e.g. ADDB immediate encoded as `C4` = ANDB, ADDA extended encoded as `B4` = ANDA); immediate mode on A stores the result value in ROM instead of the operand.
- **SUB**: memory modes compute `operand - register` instead of `register - operand`; extended SUBD adds instead of subtracts; immediate D stores the operand instead of the result; wrong result flags.
- **ASL/ASR**: carry extracted with `Integer.toBinaryString(...).substring(size-3, size-2)` crashes for small values; value written with `intToHex(...).substring(2)` truncation issues.
- **INC/DEC**: `instr_inc`/`instr_dec` `'B'` cases write to A; `instr_inc` uses opcodes `4F`/`5F` (which are CLRA/CLRB) instead of `4C`/`5C`; DEC/INC memory extended writes the address bytes in reversed order (low byte first).
- **Flags/branches**: signed branches use wrong conditions (`BGE`: N==0 || Z==1; `BGT`: N==0 && Z==0; `BHI`/`BLS` ignore carry; `BLT`/`BLE` ignore V); flags N/Z/V/C in arithmetic helpers are approximate/incorrect; `ArchitecteInterne.setS`/`setU` overwrite C and V when the value is > 256; `ABX` modifies flags although 6809 ABX affects none.
- **Stack**: `rows`/`rowu` counters are used as a fake stack pointer for PUL; `instr_pul` increments rows/rowu strangely and reads row 1024; push/pull ordering and 16-bit register byte order are wrong; `PSHU`/`PULU` effectively unusable; `setROMpsh` emits incomplete opcodes for X/Y/U and wrong order for Z (uses 10/20/40 instead of 1E/1F postbytes).
- **TFR/EXG**: always writes postbyte `80` regardless of registers; parsing fragile; EXG with D,X etc. mishandled.
- **ORG**: range check `hexToDecimal(adresse.substring(1)) - 5120` mismatched with caller (above); the code comment says `ORG $B000` but `$B000 - 5120` is out of range, so only `$1400-$17FF` would have been valid (if double substring were fixed).
- **ROM/RAM access**: any address outside 0x0000-0x03FF throws `ArrayIndexOutOfBoundsException`; `ROM.setStringToColumn1` writes 2 rows for 4-hex values without upper-bound check.
- **UI**: `new ImageIcon("UPanle.png")` relative to the working directory (fails unless launched from the project folder); Swing frames created on the main thread instead of the EDT; error handler calls `new_prog.doClick()` which resets the machine (yet execution continues because the error is swallowed); `highlightLine` produces BadLocationException traces.

---

## 6. The rebuilt working version

### 6.1 What was built

- **`src/swing/Simulator.java`** (1,811 lines): new UI-independent core.
  - Two-pass assembler: labels resolved to real ROM addresses, validation of operands/immediates, real Motorola 6809 machine-code encoding written into ROM.
  - Interpreter with correct 6809 semantics for the supported subset, proper condition codes (N, Z, V, C, H, plus E/F/I), correct signed/unsigned branch conditions (BGE/BLT/BGT/BLE use N/V; BHI/BLS use C/Z; BMI/BPL, BVC/BVS, BCC/BCS, BEQ/BNE, BRA, BSR).
  - Instructions (complete list from the authors' `instructions-6809_compress.pdf`): `LDA/LDB/LDD/LDX/LDY/LDS/LDU`, `STA/STB/STD/STX/STY/STS/STU`, `ADDA/ADDB/ADDD/ADCA/ADCB`, `SUBA/SUBB/SUBD/SBCA/SBCB`, `DAA`, `CMPA/CMPB/CMPD/CMPX/CMPY/CMPS/CMPU`, `ANDA/ANDB/ORA/ORB/EORA/EORB/BITA/BITB/ANDCC/ORCC`, `CLR/CLRA/CLRB`, `NEG/NEGA/NEGB`, `COM/COMA/COMB`, `INC/INCA/INCB`, `DEC/DECA/DECB`, `ASL/LSL` (A/B/memory), `ASR` (A/B/memory), `LSR` (A/B/memory, logical), `ROL/ROR`, `TST/TSTA/TSTB`, `MUL`, `ABX`, `SEX`, `CWAI`, `TFR`, `EXG`, `PSHS/PSHU/PULS/PULU` (register lists incl. DP, CC, PC), `JMP`, `JSR`, `BSR`, `RTS`, `RTI`, `BRA/BRN/BCC/BHS/BCS/BLO/BEQ/BNE/BGE/BLT/BGT/BLE/BHI/BLS/BMI/BPL/BVC/BVS`, `LEAX/LEAY/LEAS/LEAU`, `NOP`, `SWI`; pseudo-instructions `ORG`, `EQU`, `DB`, `END`.
  - Addressing modes: immediate `#$xx/#$xxxx`, direct `$xx` (DP-relative), extended `$xxxx`, indexed `,X`, `,X+`, `,X++`, `,-X`, `,--X`, `n,X`, `A,X`, `B,X`, `D,X` (X/Y/U/S), indexed indirect `[,X]`, `[n,X]`, `[$xxxx]`; automatic 5/8/16-bit offset encoding.
  - Flat 64 KB memory: visible RAM $0000-$03FF, ROM $1400-$17FF (read-only after assembly; `ORG $B000-$B3FF` accepted as alias), rest usable for stack/data; 100,000-instruction safety limit.
  - Line-numbered error reporting (`Line N: ...` / `Ligne N : ...` / `السطر N: ...`).
- **Interface rebuilt with the same original layout**: `Menu` (Editor button + View menu), `Editeur` (Run / Step / New buttons, line highlighting), `ArchitecteInterne` (register/flag dashboard with original `UPanle.png` background), `Programme` (execution trace, address + instruction), `RAM` and `ROM` views (live tables bound to simulator memory).
- **Languages**: Français, English, العربية via a new `Language / Langue / اللغة` menu, switchable at runtime without restart; Arabic uses right-to-left orientation and Tahoma font; default follows the system locale.
- **Fixes**: all bugs listed in section 5, plus resources packaged in the jar (works from any folder), proper Swing EDT usage, robust error handling/reset, live RAM/ROM views.

### 6.2 Tests (all passing)

| Test | Coverage | Result |
|---|---|---|
| `SimulatorTest` | 107 checks: loading, opcodes, all addressing modes, flags, signed/unsigned branches, stack, JSR/BSR/RTS, memcpy, indirect, DP, ORG alias, ADC/SBC/BIT/EOR/DAA/TST/CWAI/DB/EQU, error handling, infinite-loop guard | `Tests OK: 107  Echecs: 0` |
| `ExamplesCheck` | 6 example programs (addition, loop, memcpy, stack, subroutine, EQU/DB/DAA) | `Examples OK: 6/6` |
| `LocalizationTest` | FR/EN/AR strings, localized error messages, live language switch, Arabic RTL | `Localization OK (FR/EN/AR)` |
| `GuiSmokeTest` | Run/Step/New buttons, simulator state, RAM view, Menu construction | `GUI smoke test OK` |

### 6.3 Packaging / deliverables

- `MOTO6809-rebuilt.jar` — compiled application (Main-Class `swing.Menu`).
- `runtime/` — bundled minimal Java 21 runtime (Temurin 21.0.13.1, `java.base` + `java.desktop`, 46.4 MB), so no Java installation is needed.
- `dist/MOTO6809-1.0.1.exe` — single-file Windows installer (35.0 MB), built with `jpackage` (JDK 21) and WiX Toolset 3.14; per-user install (no admin), installs to `%LOCALAPPDATA%\MOTO6809`, creates Desktop and Start Menu shortcuts (`/quiet` supported). Tested: silent install + launch of installed exe OK.
- `dist/MOTO6809/MOTO6809.exe` — portable app folder (47 MB) with embedded runtime; run directly.
- `MOTO6809-rebuilt.zip` — full package (100 MB): source, tests, docs, examples, jar, runtime, installer and portable exe.
- `examples/` — 6 assembly example programs; `docs/` — original PDF reports + this report; `resources/` — original images + new icon.
- `README.md` (English), `README.ar.md` (Arabic), `LICENSE-NOTICE.md` (license findings + attribution).
- Suggested credit line: *“MOTO6809 — original project by Bilal Zineddine, Riadi Yahia, Achraf Sehlaoui, Nizar Senbati, Yasmine Hamdani (supervised by Mr. Hicham Benalla, module A.O, MUBS, 2024). Working rebuild (2026) by Nibal Sleem.”*

### 6.4 Update 1.0.1 — reference files received from the original authors

New reference files were added to the shared Drive (18 Dec 2026): `instructions-6809_compress.pdf`
(full list of the 6809 instructions and pseudo-instructions), `table instruction.pdf`
(6809 instruction/opcode/flag table, R. Sorek assembler manual pp. 69-70), `rapport nadi.pdf`
(project report, identical content to the original), `UPanle.png` (same original panel image)
and `ual.jpg` (screenshot of the internal-architecture panel). Using the official instruction
list and table, version 1.0.1:

- added `ADCA`, `ADCB`, `SBCA`, `SBCB` (add/subtract with carry, all addressing modes);
- added `BITA`, `BITB` (bit test), `EORA`, `EORB` (exclusive OR), `DAA` (decimal adjust A);
- added `TST`, `TSTA`, `TSTB` (test), `CWAI` (AND with CC then wait/stop), `BRN` (never branch),
  and the aliases `BHS` (= BCC) and `BLO` (= BCS);
- added the pseudo-instructions `EQU` (constant definition) and `DB` (bytes/strings in ROM),
  plus symbolic immediates (`LDA #CONST`);
- fixed `LSR` (previously mapped to ASR): now a true logical shift right with its own opcodes
  (direct 04, indexed 64, extended 74, `LSRA` 44, `LSRB` 54);
- added example `06_donnees.asm` and tests (suite now 107 checks + 6 examples, all passing);
- rebuilt the jar, installer (v1.0.1), portable exe and zip; updated the Drive copies.

---

## 7. Permission request (draft email)

> **Subject:** Permission to publish a rebuilt/fixed version of MOTO6809
>
> Hello [Name],
>
> I'm Nibal. I found the MOTO6809 simulator project (Java Swing, Motorola 6809) on Google Drive / GitHub (`BilalZineddine/MOTO6809`, `SEHLAOUI-ACHRAF/Moto6809`). The original code compiles but fails at runtime on basic programs (for example every program with `ORG` opens an error dialog, `ASLA` crashes on small values, `INCB` modifies A instead of B, the stack is unusable). I therefore rebuilt a working version: new assembler/CPU engine, fixed flags/addressing/stack bugs, kept the original interface concept (and credited it), added English and Arabic, added automated tests, and packaged it as a Windows `.exe`.
>
> Since the project has no LICENSE file, I'm asking for your permission as the authors to publish/redistribute the rebuilt version (e.g. on GitHub) with full credit to Bilal Zineddine, Yahia Riadi, Achraf Sehlaoui, Nizar Senbati and Yasmine Hamdani. Would you be okay with that, and would you like a specific license (MIT suggested) or prefer to add the license file yourselves?
>
> I can send the rebuilt version / zip and the full report (license findings, bug audit, changes) so you can review it first.
>
> Thank you,
> Nibal Sleem

---

## 8. Conclusion

- The original project is **unlicensed** (all rights reserved by the five authors).
- The original code has serious runtime and logic defects; a working, tested, trilingual, packaged rebuild now exists.
- Publishing the rebuild requires the authors' permission; contact channels above are public and sufficient to obtain it. Once they agree, add a `LICENSE` file (MIT suggested) with the attribution line and publish with credit.
