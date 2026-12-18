; Exemple 4 : pile - sauvegarde et restauration de registres
; Resultat : A = $AB, X = $1234, S = $0400
        ORG $1400
        LDS #$0400
        LDA #$AB
        LDX #$1234
        PSHS A,B,X
        CLRA
        CLRB
        LDX #$0000
        PULS A,B,X
        END
