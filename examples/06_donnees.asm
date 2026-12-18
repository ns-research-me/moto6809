; Exemple 6 : constante EQU, donnees DB, DAA (BCD) et TST
; Resultat : RAM[$0010] = $42 (15+27 en BCD), RAM[$0011] = $AB (1er octet de DATA)
CONST   EQU $0010
        ORG $1400
        LDA #$15
        ADDA #$27
        DAA
        STA CONST
        LDX #DATA
        LDA ,X
        STA $0011
        TSTA
        END
DATA:   DB $AB,$CD,"OK"
