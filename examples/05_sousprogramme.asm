; Exemple 5 : sous-programme JSR/RTS et branchements signes
; Resultat : A = $05
        ORG $1400
        LDS #$0400
        LDA #$01
        JSR ajoute2
        BSR ajoute2
        BRA fin
ajoute2:
        ADDA #$02
        RTS
fin:    END
