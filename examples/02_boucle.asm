; Exemple 2 : boucle - somme 3+3+3+3+3 = 15 ($000F)
; Resultat : D = $000F, RAM[$0010..$0011] = 00 0F
        ORG $1400
        LDS #$0400
        LDD #$0000
        LDX #$0005
loop:   ADDD #$0003
        LEAX -1,X
        BNE loop
        STD $0010
        END
