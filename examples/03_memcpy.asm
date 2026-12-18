; Exemple 3 : copie de 4 octets de $0100 vers $0200
; (placez des valeurs en RAM $0100..$0103 avant l'execution,
;  ou utilisez un programme qui les initialise)
        ORG $1400
        LDX #$0100
        LDY #$0200
        LDB #$04
MEMCPY: LDA ,X+
        STA ,Y+
        DECB
        BNE MEMCPY
        END
