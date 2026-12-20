# Wording

Texte: Englisch in `app/src/main/res/values/strings.xml` (Standard für alle Sprachen ohne eigene
Übersetzung), Deutsch in `values-de/strings.xml`. Beide Dateien haben dieselben Schlüssel.
Sprachnamen („Deutsch“, „English“) stehen immer in ihrer eigenen Sprache.

Begriffe, überall gleich verwendet:

| Begriff | Bedeutung |
|---|---|
| **Aufnahme / aufnehmen / aufzeichnen** | Das Mikrofon nimmt auf (die ganze Nacht) bzw. ein einzelner aufgenommener Clip |
| **Nacht** | Eine Aufnahme vom Start („Ab ins Traumland“) bis „Aufnahme beenden“ |
| **Ereignis** | Etwas, das die App in einer Aufnahme erkannt hat (Sprechen, Murmeln, Schnarchen, Husten, Niesen, Geräusch) |
| **Moment** | Ein gemerktes Ereignis (Herz) |
| **auswerten** | Erkennen und einordnen (Geräusche) bzw. Sprache in Text umwandeln |
| **löschen** | Endgültig entfernen (statt „aufräumen“) |

## Geänderte Texte (Version 0.0.5)

| Schlüssel | Alt | Neu |
|---|---|---|
| `show_title` | Was möchtest du sehen? | Was möchtest du aufzeichnen? |
| `sens_hint` | „Ganz genau“ findet auch leises Flüstern, meldet aber mehr Geräusche. | „Ganz genau“ nimmt auch leises Flüstern auf, aber auch mehr Nebengeräusche. |
| `rec_listening` | Ich höre zu · seit %1$s | Aufnahme läuft · seit %1$s |
| `rec_analysing` | wird ausgewertet … | Neue Aufnahmen werden ausgewertet … |
| `phase_transcription` | Sprache | Text wird erkannt |
| `phase_sounds` | Geräusche | Geräusche werden eingeordnet |
| `notif_channel_desc` | Läuft während der Nachtaufnahme | Wird angezeigt, solange Moonlight aufnimmt oder auswertet |
| `notif_recording` | Moonlight hört zu | Moonlight nimmt auf |
| `notif_stop` | Stopp | Aufnahme beenden |
| `mic_needed` | Ich brauche das Mikrofon, um zuzuhören. | Ich brauche das Mikrofon, um aufzunehmen. |
| `setup_card_text` | Damit dein Handy Moonlight nachts nicht beendet, sind einmalig zwei Einstellungen nötig. | Damit dein Handy Moonlight nachts nicht beendet, sind einmalig ein paar Einstellungen nötig. |
| `filter_what` | Was zeigen? | Was anzeigen? |
| `cleanup_title` | Alte Nächte aufräumen nach | Alte Nächte automatisch löschen nach |
| `cleanup_hint` | Gemerkte Momente bleiben immer. Gerade belegt: %1$s GB. | Gemerkte Momente werden nie gelöscht. Belegt: %1$s GB. |
| `saved_hint` | Gemerkte Momente bleiben immer erhalten, auch wenn alte Nächte automatisch aufgeräumt werden. | Gemerkte Momente bleiben immer erhalten, auch wenn alte Nächte automatisch gelöscht werden. |
| `diag_packing` | Packe ZIP … | ZIP-Datei wird erstellt … |
| `record_hint` | – (neu) | Ausgeschaltetes wird erkannt, aber nicht gespeichert. Bereits gespeicherte Ereignisse bleiben erhalten. |

## Verhalten zu „Was möchtest du aufzeichnen?“
Ist eine Kategorie ausgeschaltet, erkennt die App sie weiterhin (damit z. B. Schnarchen nicht als
Sprechen eingeordnet wird), speichert das Ereignis aber nicht. Enthält eine Aufnahme nur solche
Ereignisse, wird auch die Tondatei gelöscht. Bereits gespeicherte Ereignisse werden nicht nachträglich gelöscht.

## Begriffe Deutsch ↔ Englisch

| Deutsch | English |
|---|---|
| Aufnahme / aufnehmen | Recording / record |
| Nacht | Night |
| Ereignis | Event |
| Moment (gemerkt) | Moment (saved) |
| Merken / Gemerkt | Save / Saved |
| auswerten | analyze |
| Text erkennen | transcribe |
| Sprechen, Murmeln, Schnarchen, Husten, Niesen, Geräusch | Talking, Mumbling, Snoring, Coughing, Sneezing, Noise |
| Rückblick | Review |
| Für Profis | For experts |
| Ab ins Traumland | Off to dreamland |

## Neue Texte: Sprache (Version 0.0.5)

| Schlüssel | Deutsch | English |
|---|---|---|
| `lang_app_title` | Sprache der App | App language |
| `lang_system` | System | System |
| `lang_speech_title` | Welche Sprache sprichst du im Schlaf? | Which language do you speak in your sleep? |
| `lang_auto` | Automatisch | Automatic |
| `lang_speech_hint` | Damit ich deine Worte richtig aufschreibe. „Automatisch“ erkennt die Sprache bei jeder Aufnahme neu – bei kurzen, genuschelten Sätzen ist das weniger zuverlässig. | So that I write down your words correctly. “Automatic” detects the language anew for every recording – that is less reliable for short, mumbled sentences. |
| `model_text` | … Das mitgelieferte Modell versteht Deutsch, Englisch und viele weitere Sprachen. (war: „ist für Deutsch optimiert“) | … The included model understands German, English and many other languages. |

## Neue Texte: Auswertung läuft noch (Version 0.0.7)

Regel: „Es war eine ruhige Nacht“ / „Alles ruhig“ erscheint nur, wenn **alle** Aufnahmen
ausgewertet sind und nichts gefunden wurde. Vorher sagt die App, dass ausgewertet wird.

| Schlüssel | Deutsch | English |
|---|---|---|
| `review_analysing_title` | Wird ausgewertet … | Analyzing … |
| `review_analysing_text` | Deine Aufnahmen werden gerade ausgewertet und sind gleich da. | Your recordings are being analyzed right now and will be here shortly. |
| `clip_analysing` | 02:14 Uhr · wird ausgewertet … | 2:14 AM · being analyzed … |

## Neue Texte: mehrere Aufnahmen in einer Nacht (Version 0.0.8)

Eine **Nacht** umfasst alle Aufnahmen, die am selben Schlaf-Tag (12 bis 12 Uhr) gestartet wurden.

| Schlüssel | Deutsch | English |
|---|---|---|
| `night_recordings` | 3 Aufnahmen: 23:04–02:13, 03:40–06:55, … | 3 recordings: 11:04 PM–2:13 AM, … |

## Aufnahme-Bildschirm (Version 0.0.8)

| Schlüssel | Alt | Neu (Deutsch) | English |
|---|---|---|---|
| `rec_none_yet` | Noch keine Ereignisse | *(entfällt – vor dem ersten Ereignis steht nichts)* | – |
| `rec_analysing` | Neue Aufnahmen werden ausgewertet … | *(entfällt)* → `review_analysing_title` „Wird ausgewertet …“, nur für die laufende Aufnahme | Analyzing … |
| `rec_hearing` | – | Ich höre gerade etwas … | I’m hearing something … |
