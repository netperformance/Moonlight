"""Simuliert eine 8-h-Nacht mit der App-Warteschlange (Stufe 1 vor Stufe 2, ein Worker).

Eingaben: gemessene Kosten (Sekunden) – z. B. vom Handy:
  --classify  Sekunden Rechenzeit pro Sekunde Clip für YAMNet+EfficientAT
  --whisper   Sekunden pro Sprachereignis (Durchschnitt, kurze Clips mit audio_ctx)
  --load      einmaliges Laden aller Modelle beim Start (läuft parallel zur Aufnahme)
Ausgabe: maximaler Rückstand und Wartezeit nach dem Stopp für 5 % und 20 % Geräuschanteil.
"""
import argparse, random
ap = argparse.ArgumentParser()
ap.add_argument("--classify", type=float, required=True)
ap.add_argument("--whisper", type=float, required=True)
ap.add_argument("--load", type=float, default=30)
ap.add_argument("--speech_share", type=float, default=0.25, help="Anteil der Ereignisse mit Sprache")
a = ap.parse_args()

def night(sound_share, hours=8, seed=1):
    rnd = random.Random(seed)
    T = hours * 3600
    t, arrivals = 0.0, []
    mean_seg = 9.0                                  # Segment inkl. 2 s Vorlauf + 3 s Nachlauf
    gap = mean_seg * (1 - sound_share) / sound_share
    while True:
        t += rnd.expovariate(1 / gap)
        L = min(60, max(3.5, rnd.gauss(mean_seg, 4)))
        t += L
        if t > T: break
        arrivals.append((t, L))
    arrivals.append((T, 9.0))                       # Worst case: kurz vor dem Stopp noch gesprochen
    busy_until = a.load
    stage2 = []                                     # (ready_time, cost)
    max_backlog_s = 0
    for t_end, L in arrivals:
        start = max(t_end, busy_until)
        busy_until = start + a.classify * L
        if rnd.random() < a.speech_share or t_end == T:
            stage2.append(a.whisper)
        # Stufe 2 läuft, wenn bis zum nächsten Clip Zeit ist (hier vereinfacht: sofort danach)
        while stage2 and busy_until < t_end + 1e9:
            busy_until += stage2.pop()
            break
        max_backlog_s = max(max_backlog_s, busy_until - t_end)
    for c in stage2: busy_until += c
    wait = max(0.0, busy_until - T)
    return len(arrivals), max_backlog_s, wait

for share in (0.05, 0.20):
    n, mb, w = night(share)
    print(f"Geräuschanteil {int(share*100):2d} %: {n:4d} Clips/Nacht, max. Rückstand {mb/60:5.1f} min, Wartezeit nach Stopp {w:5.1f} s")
