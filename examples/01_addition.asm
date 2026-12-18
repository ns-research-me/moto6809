; Exemple 1 : addition de deux nombres
; Resultat : A = $08, RAM[$0010] = $08
        ORG $1400
        LDA #$05
        ADDA #$03
        STA $0010
        END
