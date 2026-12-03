# Diktat – Sprechen, Text kopieren, in Notizen einfügen

Kleine Android-App (ab Android 10, getestet für Android 12 / OxygenOS 12.1):

- **🎤 Sprechen**: Die App hört zu, bis du auf **Stopp** drückst. Was du gesagt hast, wird als Text ins Feld geschrieben. Den Text kannst du danach noch von Hand korrigieren.
- **Kopieren**: legt den Text in die Zwischenablage, damit du ihn in deine Notizen einfügen kannst (lange tippen → Einfügen).
- **Teilen**: schickt den Text direkt an eine App, z. B. an Notizen, Google Keep oder OneNote.
- **Vorlesen**: liest den Text laut vor. Noch einmal tippen stoppt das Vorlesen.
- **Sprache**: schaltet zwischen Deutsch und Englisch um.
- Der Text bleibt erhalten, auch wenn du die App schließt.

Die Spracherkennung nutzt den Google-Dienst, der auf dem Handy schon installiert ist (Google-App).

---

## So bekommst du die App aufs Handy

### Weg A – ohne Installation, über GitHub (am einfachsten)

1. Lege ein kostenloses Konto auf <https://github.com> an.
2. Erstelle oben rechts über **+ → New repository** ein Repository, z. B. `diktat`. Es kann **Private** sein.
3. Klicke auf **uploading an existing file** und ziehe den **Inhalt** des entpackten Ordners `Diktat` hinein.
   Wichtig: Auch den versteckten Ordner `.github` mit hochladen. Falls dein Dateimanager ihn nicht anzeigt: Unter Windows im Explorer „Ansicht → Ausgeblendete Elemente“ aktivieren, am Mac `Cmd + Shift + .` drücken.
   Danach auf **Commit changes** klicken.
4. Öffne den Reiter **Actions**. Dort läuft automatisch „APK bauen“, das dauert etwa 3–5 Minuten.
5. Wenn ein grüner Haken erscheint, klicke den Lauf an. Unten unter **Artifacts** findest du **Diktat-APK**. Lade die Datei herunter und entpacke sie. Darin liegt `app-debug.apk`.
6. Schick die APK aufs Handy, z. B. per Mail, Google Drive oder USB-Kabel, und öffne sie dort.
   Android fragt, ob die App aus dieser Quelle installiert werden darf. Erlaube das einmalig für die App, mit der du die Datei öffnest (Dateimanager, Drive …).

### Weg B – mit Android Studio

1. Installiere Android Studio: <https://developer.android.com/studio>
2. Öffne über **File → Open** den Ordner `Diktat` und warte, bis „Gradle sync“ fertig ist. Beim ersten Mal lädt Android Studio einiges herunter.
3. Am Handy aktivierst du die Entwickleroptionen: **Einstellungen → Über das Telefon → Versionsnummer** 7× antippen. Danach unter **Einstellungen → System → Entwickleroptionen** das **USB-Debugging** einschalten.
4. Verbinde das Handy per USB und drücke in Android Studio auf ▶ **Run**.
   Oder erstelle nur die APK über **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

---

## Beim ersten Start

- Auf **Sprechen** tippen und dann **Mikrofon erlauben** antippen.
- Wenn „Keine Internetverbindung“ erscheint, kannst du die Erkennung offline nutzen. Lade dafür die Sprache herunter: **Google-App → Einstellungen → Sprache → Offline-Spracherkennung → Deutsch**.
- Bei OnePlus/OxygenOS gilt: Falls das Zuhören nach kurzer Zeit abbricht, unter **Einstellungen → Apps → Diktat → Akku** die Option „Nicht optimieren“ wählen.
