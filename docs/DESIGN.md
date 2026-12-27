# Veto: Designkonzept

## Die Idee

**Rund 70 Engines stimmen ab. Jede kann ein Veto einlegen.**

Alles Besondere an der App kommt aus diesem Satz. Was sich nicht daraus ableiten lässt, ist normales Material 3.

- **Gefühl:** ruhig und souverän, mit einer Prise Drama. Wie ein Gremium, das kurz berät und dann klar antwortet.
- **Nicht:** Hacker-Film, Angstmache, Antivirus-Werbung, Konfetti.

### Entschieden

| Frage | Entscheidung |
|---|---|
| Charakter | Ruhig, Drama nur beim Urteil |
| Ringform | Kantige Segmente |
| Farben | Eigenes Indigo als Standard, Material You per Schalter |
| Details in 4.0 | Ring abtasten, Mini-Ringe, Teilen-Bild |
| Neue Funktionen in 4.0 | Dateien an Veto teilen, App deinstallieren, Widget |
| Startseite | Ring deiner Apps statt Punktzahl |
| Wortwahl | Veto als Standard, Detection per Einstellung |
| Veröffentlichung | Ein großes 4.0 |
| Später | Meinungsänderungen |

### Die Prise Drama

Drama gibt es nur an **einer** Stelle: beim Urteil nach einem neuen Scan.

- Davor wird der Ring für 250 ms ganz still.
- Vetos springen kräftig heraus, mit hartem Schlag.
- Beim erneuten Öffnen eines Berichts entfällt beides. Der Ring ist sofort da.

## Der Stimmenring

Ein Segment pro Engine, überall dasselbe Bauteil.

| Stimme | Daten | Aussehen |
|---|---|---|
| Kein Einwand, ausdrücklich | `harmless` | kräftig grün, liegt im Ring |
| Kein Einwand, nichts gefunden | `undetected` | gedämpftes Grün, liegt im Ring |
| Verdacht | `suspicious` | bernsteinfarben, 4 dp nach außen |
| Veto | `malicious` | rot, 8 dp nach außen |
| Enthaltung | `type-unsupported`, `timeout`, `confirmed-timeout`, `failure` | nur Kontur |
| Noch offen | noch kein Ergebnis | blasser Punkt |

Ring, Balken, Engine-Liste und Abtasten nehmen dieselben Farben aus `VoteRingDefaults.engines()`. Bei Dateien sagen die meisten Engines nur `undetected`, deshalb ist auch das gedämpfte Grün klar ein Grün. Der App-Ring, das Widget und das Teilen-Bild bleiben indigo: Dort zählt ein Segment eine App, oder das Bild soll als Veto erkennbar sein.

### Maße (Startwerte, am Gerät nachschärfen)

| | Groß | Mini |
|---|---|---|
| Durchmesser | 216 dp | 46 dp |
| Segmentlänge | 20 dp | 5 dp |
| Lücke | etwa 2 dp | keine |
| Ecken | 1,5 dp | 0 |

- **Reihenfolge:** alphabetisch nach Engine, Start oben. So bleibt der Platz einer Engine möglichst gleich.
- **Mini-Ring:** 70 Segmente wären auf 46 dp nur Matsch. Er zeigt deshalb einen durchgehenden Bogen in dem Grün, das überwiegt, aus dem nur Vetos und Verdachtsfälle herausstehen, jeweils mindestens 3 dp breit. Liegen mehrere nebeneinander, verschmelzen sie. Bei sehr vielen Vetos fasst er zusammen, bleibt dabei aber beim echten Anteil: Vierzig von zweiundsiebzig ergeben einzelne Bögen mit sichtbaren Lücken, keinen vollen Ring.
- **Farbenblind lesbar:** Ein Veto erkennt man auch an der Position.
- **Gesamtzahl:** ohne Enthaltungen, wie heute in `AnalysisStats.total`.
- **TalkBack:** ein Satz: „67 engines, 3 vetoes, 5 abstained.“

## Die großen Momente

### 1. Die Beratung (Warten)

Das ganze Fenster zwischen Start und Urteil. Der Ring bleibt immer an derselben Stelle, darunter wechselt der Text.

| Zustand | Ring |
|---|---|
| `CHECKING`, `SUBMITTING` | blasse Punkte, ein Licht läuft einmal pro 2 s herum |
| Upload-Frage | unten eine Lücke, davor wartet das Blatt |
| `UPLOADING` | so viele Punkte leuchten in der Akzentfarbe, wie schon übertragen ist, Prozent in der Mitte |
| `ANALYZING` | nur die blassen Punkte, sie atmen leicht versetzt, die Wartezeit in der Mitte |
| `FETCHING` | die Punkte werden still |
| Limit pro Minute | vier Blöcke, die sich bis zur nächsten freien Anfrage füllen |
| Tageslimit, Fehler, abgebrochen | stille Punkte |

**Nie Stimmen vortäuschen.** `AnalysisAttributes.stats` ist modelliert, das Polling wertet aber nur `status` aus. Ob VirusTotal während `in-progress` brauchbare Zwischenstände liefert, ist noch nicht getestet, weil dafür ein API-Schlüssel nötig ist. Deshalb rasten während der Analyse keine Stimmen ein, und das Fenster sagt es: „No votes are in yet. They all arrive together at the end.“ Ein Segment ist immer eine abgegebene Stimme, deshalb zeigt die ganze Beratung nur leere Plätze. Der Ring füllt sich genau einmal: beim Urteil.

- **Übergang:** Die Punkte wandern ohne Sprung an ihren Platz im Bericht. Dort beginnt das Urteil. Ein schneller Scan wartet nicht künstlich.
- **Abbrechen** sagt, was VirusTotal schon hat: nichts, vielleicht einen Teil, oder alles. Hochgeladenes lässt sich nicht zurückholen.
- **Limit:** Die Sekunden kommen aus der Antwort von VirusTotal oder aus den eigenen gezählten Anfragen. Sind sie nicht bekannt, steht dort nur „in about a minute“. „Try again“ geht erst, wenn wieder eine Anfrage frei ist.
- **Upload-Frage:** „It hasn’t left your phone.“ gilt für die Datei. Ihre Prüfsumme wurde nachgeschlagen, deshalb steht dort nicht „Nothing“.

### 2. Das Urteil (Ergebnis)

1. 250 ms Stille.
2. Segmente rasten reihum ein, 600 ms.
3. **Kein Veto:** Der Ring schließt sich, ein weicher Schlag.
4. **Vetos:** Sie springen heraus, federnd, zusammen höchstens 400 ms. Höchstens drei harte Schläge.

Bis zum Urteil sind Karte und Stimmen neutral grau, auch die Umrisse der Enthaltungen. Farbe, Texte und die Karten darunter erscheinen erst mit dem Urteil, sonst verraten sie es vorab. Die Stille beginnt, wenn der Bildschirmwechsel vorbei ist. Hakt ein Bild, wartet der Ablauf kurz, statt die Vetos zu überspringen.

Verkündet wird jedes Ergebnis genau einmal. Nach einer Drehung, beim Zurückkommen und bei gespeicherten Berichten steht das Endbild sofort da. Ist die App sichtbar, kommt keine zusätzliche Benachrichtigung.

Tippen überspringt alles. Ein einzelnes Veto bleibt leiser als vierzig: ein Schlag, kein roter Vollflächen-Hintergrund. Es kann ein Fehlalarm sein.

### 3. Meinungsänderung (später)

Beim Öffnen gespeicherter Scans lädt `openSaved` den Bericht neu und überschreibt den alten. Später vor dem Überschreiben vergleichen: „2 engines changed their mind since June.“

## Die feinen Details

### Reihenfolge im Bericht

Der Bericht beantwortet Fragen in der Reihenfolge, in der man sie stellt. `reportRows` legt sie fest.

1. **Was ist das Ergebnis, und was soll ich tun?** Ring, Urteil, ein Satz Rat. Melden Engines, dass eine Seite eine Marke nachahmt, steht das direkt darunter: „Seems to imitate PayPal“.
2. **Wer hat Einwände?** Die Engines mit Veto, dann mit Verdacht, direkt unter dem Urteil. Mehr als fünf stehen hinter „Show all“.
3. **Wie haben alle abgestimmt?** Ein geteilter Balken mit Legende, wie ein aufgerollter Ring: Vetos stehen heraus, auch eine einzelne Stimme bleibt sichtbar. Alle übrigen Engines darunter, zugeklappt.
4. **Was wurde geprüft?** Name, Art und Größe, oder Adresse, Website und ihr Alter.
5. **Verlauf und Kommentare.**

„Detailed“ ergänzt die Bedrohungsnamen und am Ende die Technik in wenigen zugeklappten Gruppen. Nichts fehlt: Felder, die Veto nicht kennt, stehen unter „Everything else“. Felder mit lose beschriebenem Aufbau liest `LinkFacts.kt`; passt dort etwas nicht, fehlt nur diese Angabe, nie der Bericht. Fachbegriffe wie „Magic“ und „TrID“ stehen dort in Klammern hinter dem Klartext.

Bunt sind im Bericht nur die Stimmen. Alle Karten tragen dasselbe Indigo.

### Daten als Bild

Nur in „Detailed“, aus denselben kantigen Segmenten wie der Ring. Jeder Wert steht zusätzlich als Text da.

| Daten | Darstellung |
|---|---|
| Verlauf | Strecke mit Halten, dazwischen die vergangene Zeit |
| Einreichungen, Punktzahl, Bestandteile einer App | Zahlenkacheln |
| Community-Stimmen | Waage aus der Mitte heraus |
| Bedrohungsnamen, wahrscheinliche Dateitypen | Balken, das Häufigste zuerst |
| Android-Versionen | ein Segment pro Version, die Zielversion steht heraus |
| Weiterleitungen | Strecke von der Adresse bis zur letzten Seite |
| Beliebtheit einer Website | Punkt auf einer Skala, jeder Strich ist das Zehnfache |
| SHA-256 | Muster aus 32 Segmenten, zum Wiedererkennen, nicht zum Prüfen |

Mengen haben nur eine Farbe. Rot und Grün gibt es außer bei den Engines nur auf der Waage, denn auch das sind Stimmen.

### Ring abtasten

- Finger auf den Ring legen und entlangfahren. Beginnt die Berührung auf dem Ringband, gehört sie sofort und bis zum Loslassen dem Ring, auch außerhalb des Bandes. In der Mitte und außen scrollt die Seite. Das Halten (200 ms) ist verworfen: Am Gerät gewann oft die Seite.
- Das Segment unter dem Finger wächst um 4 dp, die Nachbarn um 2 dp.
- In der Mitte steht statt des Urteils der Engine-Name und ihr Ergebnis, zum Beispiel „Kaspersky“ und „Trojan.Generic“.
- Pro Segment ein sehr leichter Tick, bei einem Veto ein deutlicher.
- Loslassen: Nach 1 s kommt das Urteil zurück.
- Tippen auf ein Veto oder einen Verdacht scrollt zur passenden Zeile, die kurz aufleuchtet. Liegt sie hinter „Show all“, klappt die Liste dafür auf.
- Alle Informationen stehen weiterhin in der Liste. Der Ring ist nie der einzige Weg.
- Beim ersten Ergebnis erscheint einmal „Slide along the ring to meet the engines“.
- **TalkBack:** Der Ring ist ein Regler. Lauter und leiser gehen von Engine zu Engine, Doppeltippen springt zur Zeile.
- Sind nur Summen bekannt, gibt es nichts abzutasten, und der Ring bleibt still.

### Mini-Ringe

- Stehen in den gespeicherten Berichten und in der App-Liste.
- Die Zeile trägt zusätzlich die Farbe des Ergebnisses, denn der kleine Ring allein unterscheidet zu wenig: Vetos rot, Verdacht orange, ohne Veto ein Hauch Grün. Unbekannt ist neutral gefüllt, noch nicht geprüft nur umrandet. Das Ergebnis steht immer auch als Text da.
- In der App-Liste steht das Prüfdatum vor der Version und der Paketname in einer eigenen Zeile, damit es nie abgeschnitten wird.
- Ein neuer Eintrag merkt sich die Stimmen in Kurzform. Ältere kennen nur die Summen: Der Ring zeigt dann die richtige Anzahl, aber nicht den Platz der Engine.
- Beim Öffnen wächst der Mini-Ring zum großen Ring. Dabei teilt sich der Bogen in einzelne Segmente.
- Beim Zurückgehen läuft es rückwärts, auch mit der Zurück-Geste.
- Beim Scrollen bleiben sie unbewegt.
- Ein gespeicherter Bericht öffnet sofort. Eine neuere Fassung wird danach geholt, und eine Zeile sagt es.

### Teilen-Bild

- Hochformat 4:5, 1080 × 1350 px, immer in Indigo und dunkel. So ist es sofort als Veto erkennbar.
- Inhalt: Ring, Urteil, Zahl der Engines, Datum, kleines Logo.
- **Dateiname und URL sind standardmäßig aus**, per Schalter in der Vorschau. Jeder Link steht entschärft da: `hxxps://example[.]com/login`. Zugangsdaten und alles nach „?“ fehlen, denn darin stecken oft persönliche Kennungen. Ein überlanger Rechnername behält sein Ende, weil dort steht, wem er gehört.
- Es folgt der gewählten Wortwahl, aber weder Schriftgröße noch Farben des Telefons.
- Das Teilen als Text bleibt als zweite Option. Hat eine Engine etwas einzuwenden, ist der Link auch dort entschärft.
- Entsteht komplett auf dem Gerät. Nur die ausgewählte App darf genau dieses Bild lesen. Bilder, die älter als eine Stunde sind, löscht Veto beim nächsten Start oder Teilen; der Dateiname verrät nichts.

### Kleine Zustände

| Ort | Was passiert |
|---|---|
| Upload-Frage | Der Ring hat unten eine Lücke, die Datei wartet davor |
| Zustimmung | Die Datei gleitet hinein, die Lücke schließt sich |
| Ablehnung | Die Datei gleitet zurück, ohne Fehlerton |
| Rate-Limit | Vier Blöcke, die sich in dieser Minute füllen |
| Leere Liste | Ein leerer Ring aus Konturen |
| Speichern | Ein Segment springt kurz hoch |
| Löschen | Der Mini-Ring öffnet sich und verblasst. „Undo“ bringt den ganzen Bericht an seinen alten Platz zurück |
| App-Prüfung | Fortschritt an der Stelle des Knopfs „Check 100 apps“: kleiner Ring, „Checking 13 of 100“ und „Stop“. Die Farbe ist neutral: Er zählt, er urteilt nicht |
| App-Start | Der Ring schließt sich einmal um das Schild, ohne den Start zu verzögern: ab Android 12 im Startbild des Systems, das nur steht, solange Veto seine Einstellungen liest. Beim ersten Start auch über dem Schlüsselfeld |

### Texte

Kurz, erwachsen, nie panisch. Die App ist heute auf Englisch, also auch diese Texte.

Es gibt zwei Wortwahlen, umschaltbar unter „Wording“: **Veto** (Standard) und **Detection** für alle, die klare Fachsprache wollen. Zahlen und Fakten sind gleich, der App-Name und das Aussehen des Rings bleiben. Beide stehen paarweise in `strings_wording.xml` und werden nur über `Words` gelesen.

| Situation | Veto | Detection |
|---|---|---|
| Kein Fund | **No vetoes.** 67 engines had no objection. | **No detections.** 0 of 67 engines flagged this. |
| Einer | **One veto.** 66 of 67 engines had no objection. This can be a false alarm. | **1 detection.** 1 of 67 engines flagged this as malicious. This can be a false positive. |
| Mehrere | **3 vetoes.** Best not to open this. 63 of 67 engines had no objection. | **3 detections.** 3 of 67 engines flagged this as malicious. |
| Verdacht | **Some doubts.** 2 engines found something suspicious. | **2 suspicious.** 2 of 67 engines flagged this as suspicious. |
| Keine Stimmen | **No votes yet.** VirusTotal has no results for this. | **No results.** VirusTotal has no engine results for this. |
| Eine Engine | Rated harmless oder Found nothing · Has doubts · Veto, no reason given | Harmless oder Undetected · Suspicious · Malicious |
| Listen | 3 vetoes · 2 doubts · No vetoes | 3 detections · 2 suspicious · No detections |
| App-Filter | Vetoes · No vetoes · Doubts | Detections · No detections · Suspicious |
| App-Ring | 1 with doubts · 2 with vetoes | 1 suspicious · 2 with detections |
| Übersicht im Bericht | How they voted | Detection overview |
| Legende | vetoes · doubts · rated harmless · found nothing · no answer | malicious · suspicious · harmless · undetected · no result |
| Einwände im Bericht | Who objected | Who flagged it |
| Bedrohungsnamen | What the engines call it | Threat classification |
| Enthaltungen | Can’t check this kind · Took too long · Something went wrong | Type unsupported · Timeout · Failure |
| Nachschlagen | Has anyone seen this before? | Checking the VirusTotal database… |
| Upload-Frage | Nobody knows this file yet. | This file is unknown to VirusTotal. |
| Analyse | The engines are deliberating. No votes are in yet. | The engines are analyzing. No results yet. |
| Abholen | Collecting the votes… | Fetching the report… |
| Limit pro Minute | **Short recess.** Next request in about 40 seconds. | **Rate limit.** Next request in about 40 seconds. |
| Tageslimit | **Enough for today.** No more votes today. | **Daily limit.** Daily request limit reached. |
| Hinweis am Ring | Slide along the ring to meet the engines | Slide along the ring to see each engine |

Der fett gesetzte Teil steht in der Ringmitte, der Rest darunter. So sagt die Überschrift nie dasselbe wie der Ring.

Weder „No vetoes“ noch „No detections“ heißt „sicher“. „safe“, „clean“ und „100%“ kommen im Ergebnis nicht vor. Nennt eine Engine einen Fund beim Namen, steht in beiden Fassungen dieser Name.

Die Wortwahl gilt überall: Ring, Bericht, Startseite, Listen, Scan-Fenster, Benachrichtigungen, geteilter Text und TalkBack.

### Haptik

| Bedeutung | Gefühl |
|---|---|
| Segment beim Abtasten | sehr leichter Tick |
| Kein Veto | weicher Abschluss (`SUCCESS`) |
| Veto | harter Schlag (`WARNING`, bisher ungenutzt) |
| Normale Buttons | wie bisher |

## Neue Funktionen

### Startseite: Ring deiner Apps

Ersetzt die Aurora-Karte „Ready to scan“. Hier ist **jedes Segment eine App**, nicht eine Engine. Das muss dabeistehen.

- **In der Mitte:** die Zahl geprüfter Apps. Darunter „3 unknown · 1 with vetoes“.
- **Aussehen:** geprüft gefüllt, Veto nach außen, unbekannt als Kontur, ungeprüft als blasser Punkt.
- **Viele Apps:** höchstens 72 Blöcke. Darüber füllt sich der Ring von oben im Uhrzeigersinn, so weit, wie Apps geprüft sind, und ist erst voll, wenn alle geprüft sind. Darunter steht „The ring fills up as your 399 apps are checked.“ Vetos und Verdachtsfälle bleiben immer sichtbar.
- **„Check 100 apps“** steht unter dem Ring, solange Apps ungeprüft sind, mit der echten Zahl. Der Dialog davor bleibt.
- **Tippen** öffnet die App-Liste, bei Vetos oder Verdacht gleich gefiltert.
- **Noch nichts geprüft:** leerer Ring, „Your apps haven't been checked yet.“
- **Kein API-Schlüssel:** offener Ring mit Hinweis, wie bisher.
- Das Tageskontingent bleibt sichtbar, aber kleiner.
- **Keine Punktzahl.** Veto kann nicht sagen, wie sicher ein Handy ist, nur wer etwas einzuwenden hat.
- System-Apps zählen nicht mit, weil sie nie Teil der Sammelprüfung sind.

Der Ring setzt sich beim ersten Anzeigen einmal zusammen, nicht bei jedem Zurück. Er wandert in die App-Liste mit, wird dort zum kleinen Ring in der Kopfzeile und kehrt beim Zurückgehen an seinen Platz zurück. Erst dann erscheint die Zahl in der Mitte.

#### App-Liste

Der Knopf „Check 100 apps“ steht oben beim Ring. Während der Prüfung zeigt dieselbe Stelle Fortschritt und „Stop“. Nach etwas Scrollen erscheint unten rechts ein kleiner Knopf „Back to top“. Er verdeckt weder die letzte Zeile noch die Navigationsleiste.

#### Filter in der App-Liste

All · Vetoes · No vetoes · Doubts · Unknown · Unchecked, jeweils mit Anzahl. Der gewählte Filter wird immer ganz ins Bild gescrollt. Jede App steht außer in „All“ in genau einem Filter; bei Veto und Verdacht zählt das Veto. „Doubts“ gibt es nur, wenn eine App darunter fällt. Ein leerer Filter sagt in einem Satz, warum er leer ist.

#### Die vier Wege

Link, File, Apps und Saved liegen auf ruhigen, neutralen Karten. Ihre Zeichen sind aus Ringsegmenten gebaut und reagieren auf den Finger:

| Weg | Zeichen | Beim Drücken |
|---|---|---|
| Link | zwei offene Ringe | greifen ineinander |
| File | ein Blatt, so dick gezeichnet wie ein Ring, die Ecke als eigenes Segment | die Ecke knickt weiter ein |
| Apps | ein Ring aus einzelnen Blöcken | rückt auseinander |
| Saved | ein Ring mit einem Segment außerhalb | das Segment springt weiter heraus |

Dasselbe Blatt wartet bei der Upload-Frage vor dem Ring.

Verworfen: für File ein Ring mit Lücke, weil er wie ein Ein/Aus-Knopf aussah. Außerdem Zeichen aus geraden Blöcken (B), weil sie wie Diagramme und Raster aussehen und nichts mehr mit dem Ring zu tun haben. Ebenso ein großer Ring über alle vier Karten (C): schön, aber er steht in Konkurrenz zum App-Ring, die Viertel erklären nichts, und bei großer Schrift zerfällt er.

### Dateien an Veto teilen

- Veto erscheint im Teilen-Menü für Dateien, zuerst nur für eine Datei auf einmal.
- Danach läuft derselbe Weg wie bei „Check your own file“: erst der Hash, dann bei Bedarf die Frage.
- **Geteilte Dateien fragen vor dem Upload immer**, auch wenn „Ask before uploading“ aus ist. Teilen ist schnell versehentlich passiert.
- Ein geteilter Link hat Vorrang vor einem beigelegten Bild, denn manche Browser schicken beides.
- Dateinamen kommen aus fremden Apps. Steuerzeichen und umgekehrte Schreibrichtung werden entfernt, sonst sähe eine „.apk“ wie eine „.pdf“ aus.
- Leer oder nicht lesbar: ein Satz sagt es, und nichts wird nachgeschlagen oder gesendet. Dateipfade statt Freigaben lehnt Veto ab, sie könnten auf seine eigenen Daten zeigen.
- Läuft schon ein Scan: „One vote at a time. Try again when this one is done.“

### App deinstallieren

- Bei Apps mit Veto oder Verdacht gibt es im Bericht und in den App-Details den Button „Uninstall“.
- Er öffnet den Dialog von Android. Veto löscht nie selbst.
- Bei genau einem Veto oder nur Verdacht steht „App info“ zuerst, denn es kann ein Fehlalarm sein.
- Nach dem Deinstallieren verschwindet das Segment aus dem App-Ring.
- System-Apps bekommen nur „App info“. Bei Veto selbst gibt es keinen der beiden Knöpfe.
- Dafür ist `REQUEST_DELETE_PACKAGES` nötig. Damit darf Veto nur den Dialog öffnen. Wer dort abbricht, behält App und Ergebnis.

### Widget

- Zeigt den App-Ring, die Zahlen und das Datum der letzten Prüfung.
- Tippen öffnet die App-Liste. In der breiten Größe kommen „Link“ und „File“ als Schnellzugriff dazu.
- Es liest nur gespeicherte Ergebnisse und stellt **keine Anfragen im Hintergrund**.
- App-Namen stehen nie im Widget.
- Klein (2 × 2) nennt nur das Wichtigste, zum Beispiel „2 with vetoes“ und „34 of 45 · Dec 26“. Breit zeigt alles.
- Das Datum ist fest, nie „vor 5 Minuten“: Niemand zeichnet das Widget nach, und dann wäre es falsch.
- Es ändert sich nach Prüfungen, nach dem Deinstallieren (auch außerhalb von Veto) und mit der Wortwahl. Einen eigenen Takt hat es nicht.
- Ohne Schlüssel oder ohne geprüfte Apps bleibt der Ring leer, und ein Satz sagt warum.
- Es nutzt Vetos eigene Farben, auch bei Hintergrundbild-Farben. Gebaut ist es ohne neue Bibliothek.

### Bewusst nicht dabei

| Funktion | Grund |
|---|---|
| Security Score | Eine erfundene Zahl, passt nicht zur ehrlichen Abstimmung |
| Automatische Hintergrundprüfung | Schon in Issue 4 abgelehnt: zu nah an einem Antivirus, zu wenig Kontingent |
| Automatischer Upload | Widerspricht „Nothing has left your phone“ |
| Wechsel zwischen mehreren API-Schlüsseln | VirusTotal verbietet, Limits mit mehreren Konten zu umgehen (Issue 8) |
| QR-Code prüfen | Nicht ausgewählt, Idee für später |

## Farben

Die eigene Palette gibt es schon: `PrimaryLight` `#4D54D8` und `PrimaryDark` `#C0C1FF` liegen nah am Logo. Ab Android 12 sieht sie nur niemand, weil `dynamicColor` standardmäßig an ist und ein Schalter fehlt.

- **Standard:** eigene Palette.
- **Einstellung:** „Use wallpaper colors“. Bestehende Nutzer bekommen einmalig einen Hinweis darauf.
- **Pink und Cyan** aus der jetzigen Palette nur sparsam verwenden. Indigo soll führen.
- **Urteilskarte:** hell und dunkel nur ein Hauch der Urteilsfarbe. Die Zahl im Ring trägt sie kräftig. Verworfen: satte Flächen, weil Grün auf Rosa und Weinrot unruhig war, und eine neutrale Karte, weil drei Vetos dann aussahen wie eins.
- **Rot, Orange, Grün** nur für Urteile, nie als Deko. Sie bleiben vom Hintergrundbild unabhängig, wie bisher.

## Form und Bewegung

- Die Kopfleiste hat nie eine eigene Fläche. Inhalt blendet beim Scrollen unter ihr weich aus.
- Klare, leicht kantige Formen am Ring, passend zum Schild im Logo. Karten bleiben M3.
- **Nicht mehr dabei:** Wellenform, Farbverläufe und dauerhaft pulsierender Glow. Der wichtigste Knopf ist ein gefüllter M3-Button.
- Nichts bewegt sich endlos, außer es wird wirklich gewartet.
- Bei deaktivierten Systemanimationen erscheint sofort das Endbild.

## Wo Ruhe bleibt

Einstellungen, URL-Eingabe, Dateiauswahl und Suche bleiben Material 3 ohne Extras.

**Test für jedes neue Detail:**

1. Erzählt es etwas Wahres über die Abstimmung?
2. Ist die App damit genauso schnell?
3. Ist es beim fünfzigsten Mal noch angenehm?

Einmal Nein heißt weglassen.

## Umsetzung

Reihenfolge, Technik und Abnahme stehen in `UEBERGABE.md`.
