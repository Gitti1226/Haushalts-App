# Haushalts App

Native Android-App für die gemeinsame Aufgabenübersicht von Jeremy, Zoey, Lucy und Levy.

## Funktionen

- Aufgabenfelder immer in der jeweiligen Personenfarbe; „Bett beziehen“ steht unten
- Bett beziehen alle 14 Tage ab 03.01.2027, mit unabhängigen Erledigungen
- Baddienst mit wöchentlicher Rotation ab 03.01.2027
- Wäsche runterbringen jeden Sonntag für Lucy und Levy unabhängig
- Geschirrspüler immer als erstes in einem Feld, mit Rotation und Übernahme durch die nächste Person
- Ein-Tipp-Erledigung mit grünem Häkchen und großer, zentrierter Rückmeldung je Aufgabentyp
- Lokale Speicherung ohne Benutzerkonto oder Netzwerkzugriff
- Einstellungen für Namen und Rotationsstartpersonen
- JSON-Datensicherung zum Export und Import

## Build

Voraussetzung: JDK 17 und Android SDK 34.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Der Debug-APK wird unter `app/build/outputs/apk/debug/app-debug.apk` erstellt.
