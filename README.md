# Costum-Items

Ein Paper-Plugin mit besonderen Items, Fähigkeiten und Effekten. Das Plugin wird automatisch mit GitHub Actions gebaut.

## Build
Öffne den Tab **Actions** und starte **Build Plugin**. Nach erfolgreichem Build findest du die Plugin-JAR unter **Artifacts**.

## Items
- **Rift Blade** – Portal-Partikel und Rückstoß-/Schadensstoß
- **Ember Wand** – Flammenpartikel und Feuerstoß
- **Frost Axe** – Frostnova mit Einfrieren
- **Storm Hammer** – Blitz-Effekt am anvisierten Block

## Befehle
- `/customitems` – Hilfe
- `/customitems give <spieler> <blade|wand|axe|hammer>` – Item geben

Permission: `customitems.admin` (Standard: OP)

Server: Paper 1.21.4, Java 21.

Hinweis: Ohne Resourcepack bleiben die Grundtexturen Vanilla. Besondere Optik kommt über Itemnamen, Lore, Verzauberungs-Glanz und Effekte. Später kann ein optionales Pack in die Plugin-JAR integriert werden.