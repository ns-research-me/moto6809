# MOTO6809 - Version reconstruite (working rebuild)

## 1. Verification de la licence

Verifications effectuees le 18 decembre 2026 sur toutes les sources disponibles :

| Source | Fichier LICENSE / COPYING / NOTICE | Licence detectee |
|---|---|---|
| Archive Google Drive `MOTO6809-main.zip` (ID `1X_fdrLo1TOk5ggDr57MMwUqWCvsw2BE9`) | Aucun | Aucune |
| GitHub `BilalZineddine/MOTO6809` | Aucun (API `/license` -> 404) | Aucune |
| GitHub `SEHLAOUI-ACHRAF/Moto6809` | Aucun (API `/license` -> 404) | Aucune |
| README des deux depots | Aucune mention de licence | - |

**Conclusion :** le projet d'origine n'a **aucune licence explicite**. Sans licence, le droit
d'auteur s'applique par defaut : **tous droits reserves** aux auteurs.

Auteurs credites dans le README d'origine :
Bilal Zineddine, Riadi Yahia, Sehlaoui Achraf, Senbati Nizar, Hamdani Yasmine
(encadres par M. Hicham Benalla - projet du module A.O, MUBS).

Consequences pratiques :
- Vous pouvez etudier, compiler et modifier le code pour un usage personnel / pedagogique.
- Cette version reconstruite est une oeuvre derivee : elle conserve la paternite des auteurs
  d'origine (voir ci-dessus) et ajoute les corrections listees dans `README.md`.
- Pour publier / redistribuer le code (GitHub public, etc.), demandez l'accord des auteurs
  ou ajoutez une licence (MIT, GPL-3.0, etc.) avec leur autorisation. Ne presentez pas le
  travail d'origine comme le votre.

## 2. Ce qui a ete reconstruit

Le code d'origine compile avec JDK 21 (UTF-8) mais echoue a l'execution des les premiers
programmes (ORG en erreur, ASLA qui plante, INCB qui ecrit dans A, pile inutilisable...).
Voir `README.md`, section "Bugs corriges". Le moteur d'assemblage et d'execution a ete
reecrit proprement dans `src/swing/Simulator.java` ; l'interface Swing d'origine (Menu,
Editeur, ArchitecteInterne, Programme, RAM, ROM) a ete conservee avec le meme role et corrigee.

## 3. Contenu du dossier

- `MOTO6809-rebuilt.jar` : application compilee (Main-Class `swing.Menu`)
- `runtime/` : JRE 21 minimal (java.base + java.desktop) pour lancer sans installer Java
- `run.bat` : lance l'application
- `build.bat` / `test.bat` : recompiler / relancer les tests (necessite un JDK 17+)
- `src/swing/` : code source reconstruit
- `test/swing/` : tests automatiques (107 verifications coeur + test GUI)
- `examples/` : programmes assembleur 6809 d'exemple
- `docs/` : rapports PDF d'origine
- `resources/` : images d'origine (UPanle.png, Block.PNG, microPr.png)

## 4. Permission update (2026-12-18)

Permission to publish this rebuilt version under MIT was granted in December 2026 by
Yasmine Hamdani, Nizar Senbati, Achraf Sehlaoui, and Riadi Yahia. All five original
authors are credited in README.md, CONTRIBUTORS.md, and LICENSE.
