# MOTO6809 - Motorola 6809 Simulator (rebuilt version)

Original project: **MOTO6809**, a Motorola 6809 microprocessor simulator in Java Swing
by Bilal Zineddine, Riadi Yahia, Sehlaoui Achraf, Senbati Nizar, Hamdani Yasmine
(supervised by Mr. Hicham Benalla, A.O module, MUBS).

This is a working reconstruction of the code recovered from Google Drive
(`MOTO6809-main.zip`). The original compiles with JDK 21 (UTF-8), but it fails
at runtime on basic programs (verified: every `ORG $1400` program opens an error
dialog, `ASLA` crashes on small values, `INCB` modifies A instead of B, the stack
is unusable, etc. - see the bug list below).

Arabic version of this document: [`README.ar.md`](README.ar.md)

## License

MIT — see `LICENSE`. Copyright © 2024 Bilal Zineddine, Riadi Yahia, Achraf Sehlaoui,
Nizar Senbati, Yasmine Hamdani; rebuilt version © 2026 Nibal Sleem.
Permission to publish was granted by Yasmine Hamdani, Nizar Senbati, and Achraf Sehlaoui
(December 2026). See `LICENSE-NOTICE.md` and `CONTRIBUTORS.md`.

## Contributors
Original authors: Bilal Zineddine, Riadi Yahia, Achraf Sehlaoui, Nizar Senbati,
Yasmine Hamdani ([@yasminehamdani1](https://github.com/yasminehamdani1)).
Rebuilt by Nibal Sleem.

## Languages / Langues / اللغات

The interface is available in three languages, switchable at runtime from the
**Language / Langue / اللغة** menu:

- **Français** (original labels)
- **English**
- **العربية** (Arabic, right-to-left layout)

The default language follows the system locale (French, Arabic, otherwise English).
All dialogs, status messages, error messages, window titles and table headers are translated.

## Windows executable (.exe)

Two Windows x64 executables are provided in `dist/`:

- **`dist\MOTO6809-1.0.0.exe`** - Windows installer (single file, 35 MB). Per-user
  install (no administrator rights needed), creates a Start Menu folder and a Desktop
  shortcut, installs to `%LOCALAPPDATA%\MOTO6809`. Supports silent install with
  `/quiet`. Built with `jpackage` (JDK 21) and WiX Toolset 3.14.
- **`dist\MOTO6809\MOTO6809.exe`** - portable application folder (47 MB) with its own
  embedded runtime; copy the folder anywhere and double-click `MOTO6809.exe`.

## Launching from the jar / batch file

```
run.bat
```

`run.bat` uses the Java 21 runtime bundled in `runtime/` - no Java installation is
required. You can also launch it directly with:

```
runtime\bin\javaw.exe -jar MOTO6809-rebuilt.jar
```

or with an installed Java: `java -jar MOTO6809-rebuilt.jar`.

### Usage

1. The **EDITOR** window opens on the right; the **INTERNAL ARCHITECTURE** window opens on the left.
2. Write (or paste) a 6809 assembly program, for example from `examples/`:
   ```
   ORG $1400
   LDA #$05
   ADDA #$03
   STA $0010
   END
   ```
3. **Run** assembles and executes the whole program until `END`.
   **Step** executes one instruction per click (the current line is highlighted).
   **New** clears the editor and resets RAM/ROM/registers.
4. The **View** menu opens/closes the `Program` (execution trace), `RAM` ($0000-$03FF),
   `ROM` ($1400-$17FF, assembled machine code) and `Internal architecture` windows.
5. The **Editor** button in the menu shows/hides the editor window.
6. The **Language** menu switches the interface between Français, English and العربية.

On error (unknown mnemonic, unknown label, out-of-range value...), a dialog shows the
line number and the cause, then the simulator is reset (the program text stays in the
editor so you can fix it).

## Supported instruction set and syntax

One instruction per line: `MNEMONIC operand`. Comments start with `;`. Labels use
`name:` (alone or on the same line as an instruction). Mnemonics and labels are
case-insensitive.

- **Load / store**: `LDA`, `LDB`, `LDD`, `LDX`, `LDY`, `LDS`, `LDU`, `STA`, `STB`, `STD`,
  `STX`, `STY`, `STS`, `STU`
- **Arithmetic**: `ADDA`, `ADDB`, `ADDD`, `SUBA`, `SUBB`, `SUBD`, `CMPA`, `CMPB`, `CMPD`,
  `CMPX`, `CMPY`, `CMPS`, `CMPU`, `MUL`, `ABX`, `NEG`/`NEGA`/`NEGB`
- **Logic**: `ANDA`, `ANDB`, `ORA`, `ORB`, `COM`/`COMA`/`COMB`, `ANDCC`, `ORCC`
- **Shifts / rotates / inc / dec**: `ASL`/`LSL` (A/B/memory), `ASR`/`LSR` (A/B/memory),
  `ROL`, `ROR`, `INC`/`INCA`/`INCB`, `DEC`/`DECA`/`DECB`, `CLR`/`CLRA`/`CLRB`
- **Jumps and branches**: `JMP`, `JSR`, `BSR`, `RTS`, `RTI`, `BRA`, `BCC`, `BCS`, `BEQ`,
  `BNE`, `BGE`, `BLT`, `BGT`, `BLE`, `BHI`, `BLS`, `BMI`, `BPL`, `BVC`, `BVS`
- **Stack and registers**: `PSHS`, `PSHU`, `PULS`, `PULU` (lists `A,B,X...`, `DP`, `CC`, `PC`),
  `TFR`, `EXG` (registers `A`, `B`, `D`, `X`, `Y`, `U`, `S`, `DP`, `CC`, `PC`)
- **Address arithmetic**: `LEAX`, `LEAY`, `LEAS`, `LEAU`
- **Misc**: `NOP`, `SWI`, `SEX`, `ORG $1400` (or alias `ORG $B000`), `END`

### Addressing modes

| Mode | Example | Notes |
|---|---|---|
| Immediate | `LDA #$05`, `LDX #$1234` | 8 or 16 bits depending on the register |
| Direct | `STA $20` | address = DP * 256 + $20 |
| Extended | `STA $0020` | 16-bit absolute address |
| Indexed | `LDA ,X+`, `STA $10,Y`, `LDA -2,X`, `LDX ,Y++`, `LDA A,X`, `LEAX 1,X` | registers X, Y, U, S |
| Indexed indirect | `LDA [,X]`, `STA [$0050]`, `LDA [$1234]` | 16-bit pointer in memory |
| Branch | `BNE loop`, `JMP label` | label or address |

Notes:
- `$xx` = hexadecimal, `%1010` = binary, `0x1F` or decimal numbers are accepted too.
- `ORG` must be within `$1400-$17FF` (the simulator ROM); `$B000-$B3FF` is accepted as
  an alias mapped to `$1400-$17FF` (the ROM view always displays $1400-$17FF).
- The stack (`PSHS`/`PULS`) uses the S register: initialize it first (`LDS #$0400`).
- The 6809 has no `INX`/`DEX` instructions: use `LEAX 1,X` / `LEAX -1,X`.
- Memory is a flat 64 KB space: visible RAM $0000-$03FF, ROM $1400-$17FF (read-only
  after assembly), the rest is usable as memory (stack, data).
- Safety limit: 100,000 instructions maximum per run (detects infinite loops).

## Bugs fixed compared to the original version

The original code (`MOTOProject/src/swing/*.java`) compiles with JDK 21 (`-encoding UTF-8`),
but fails at runtime and has many logic errors (observed by running the original classes):

- **`ORG` always fails**: `instr_or()` strips the `$` and `instr_org()` strips another
  character (`Editeur.java` ~885/1123), so `ORG $1400` computes `0x400 - 5120` and opens
  the error dialog "Votre programme comporte des erreurs" for every program using ORG.
  The dialog does not abort execution: the program continues with `idrom` unchanged.
- **`ASLA`/`ASLB` crash**: the carry bit is extracted with `substring(size-3, size-2)`;
  for small values (e.g. A=1) this throws `StringIndexOutOfBoundsException: Range [-1, 0)`.
- **`INCB`/`DECB` write A**: `instr_inc`/`instr_dec` call `ArchitecteInterne.setA(...)` in
  the `'B'` case (verified: `LDB #$05 / INCB` leaves A=06, B=05).
- **Stack broken**: `PSHS` with S=0 uses index -1; `PULS` reads row 1024 of a 1024-row
  table (`ArrayIndexOutOfBoundsException`).
- **`END` with trailing space** or missing `END` throws `ArrayIndexOutOfBoundsException`
  in `TraiteLanguageAsmblr`; labels mixed with an instruction on the same line are skipped;
  `goto_etiquette` only handles single-digit line numbers.
- **`RAM.setData(adresse, valreg)`** in indexed `ST` (lines ~809/878) passes the address
  string as the data value and the register value as row index (wrong arguments order
  semantically), and `tmp_adr = +tmp_dep` (line ~876) overwrites the base register.
- **`Programme.clearTextArea()`**: infinite recursion (StackOverflowError).
- **UI**: `UPanle.png` loading depended on the working directory; Swing windows built
  outside the EDT; button/error state handling; incomplete reset.
- **Assembler/execution**: `while (!ligne[i].equals("END"))` broke on empty lines,
  comments, `\r`, spaces or `END` at end of file; labels limited to one digit and
  fragile; no operand validation.
- **Arithmetic bugs**: `tmp_adr = +tmp_dep` (instead of `+=`) in indexed addressing;
  `AND`/`OR` on B read A; `INC`/`DEC` on B wrote A; immediate `ADD` on D wrote the
  operand instead of the result; memory `SUB` reversed operands and `SUBD` added;
  wrong opcodes in places (`ADD`/`SUB`/`ST`/`CLR`/`INC`...).
- **Flags**: N/Z/V/C/H computed incorrectly; signed branches (`BGE`, `BLT`, `BGT`,
  `BLE`, `BHI`, `BLS`) based on N/Z instead of N/V/C/Z; `ASL`/`ASR` crashed on small
  values (substring out of bounds); `INC`/`DEC`/`ASL`/`ASR` missing for memory.
- **Stack**: `PSHS` with `S=0` indexed RAM at -1 (crash); wrong register sizes and
  stack order; `PSHU`/`PULU` unusable; incomplete `TFR`/`EXG`.
- **Memory**: access outside the 1024-byte RAM threw exceptions; RAM/ROM views not
  reliably refreshed.

The rebuilt version separates the engine (`Simulator.java`, testable without UI) from
the Swing display, assembles in two passes with correct label addresses, encodes real
6809 opcodes into ROM and implements the flags according to the 6809.

## Tests

```
test.bat
```

- `test/swing/SimulatorTest.java`: 70 checks (loading, addressing modes, opcodes, flags,
  signed/unsigned branches, stack, JSR/RTS, memcpy, errors...).
- `test/swing/ExamplesCheck.java`: runs the 5 example programs and checks results.
- `test/swing/LocalizationTest.java`: checks FR/EN/AR translations, localized error
  messages, language switching in the UI and Arabic right-to-left orientation.
- `test/swing/GuiSmokeTest.java`: UI test (Run / Step / New buttons, simulator states,
  Menu construction).

Current result: `Tests OK: 70  Echecs: 0`, `Examples OK: 5/5`, `Localization OK (FR/EN/AR)`,
`GUI smoke test OK`.

## Rebuild

With a JDK 17+ in the PATH:

```
build.bat
```

## Structure

```
MOTO6809-rebuilt/
  MOTO6809-rebuilt.jar     compiled application
  dist/
    MOTO6809-1.0.0.exe     Windows installer (single file)
    MOTO6809/MOTO6809.exe  portable .exe application folder
  runtime/                 bundled minimal Java 21 runtime (46 MB)
  run.bat, build.bat, test.bat
  src/swing/               Simulator.java, L.java (i18n FR/EN/AR), Menu.java,
                           Editeur.java, ArchitecteInterne.java, Programme.java,
                           RAM.java, ROM.java
  test/swing/              automated tests
  examples/                5 example programs
  docs/                    original PDF reports
  resources/               original images
  README.md, README.ar.md  English / Arabic documentation
  LICENSE-NOTICE.md        license findings + attribution
```

## Thank you

Thank you to the original team — Bilal Zineddine ([@BilalZineddine](https://github.com/BilalZineddine)), Riadi Yahia ([@RDYAHYA](https://github.com/RDYAHYA)), Achraf Sehlaoui ([@SEHLAOUI-ACHRAF](https://github.com/SEHLAOUI-ACHRAF)), Nizar Senbati ([@NizarSenbati](https://github.com/NizarSenbati)), and Yasmine Hamdani ([@yasminehamdani1](https://github.com/yasminehamdani1)) — for your time and for your permission to publish this rebuilt version. You are credited in [CONTRIBUTORS.md](CONTRIBUTORS.md), and as promised this project is released under the MIT License (see [LICENSE](LICENSE)), with the permission details in [LICENSE-NOTICE.md](LICENSE-NOTICE.md).
