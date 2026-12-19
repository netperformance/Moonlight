# Recognition benchmark

Tools: `tools/eval` (Python 3.12). Audio is **not** in the repository – see [TRAINING_DATA.md](TRAINING_DATA.md).

## Data (all freely licensed)
- 478 test clips, each embedded like an app segment (pre-roll, 3 s tail, room noise).
- Sounds (298): FSD50K – 40 × cough, sneeze, breathing, 132 everyday/night sounds, 6 laughter;
  Freesound – 40 × snoring. Only clips under **CC0 or CC BY**.
- Speech (180): Multilingual LibriSpeech German test (CC BY 4.0), 60 speakers × {normal, 25 dB
  quieter, muffled = low-pass 400 Hz + quiet + noise}.
- 370 further CC0/CC-BY clips from FSD50K are used **for training only** (never tested).
- 5-fold cross-validation: the fusion model never sees its test clips.

## Result (correct per category, incl. Whisper large-v3-turbo)
| Truth | v2 (0.0.4) |
|---|---|
| speech | 100 % |
| speech, quiet | 100 % |
| mumbling (synthetic) | 96.7 % |
| snoring | 85.0 % |
| coughing | 92.5 % |
| sneezing | 82.5 % |
| breathing (must not count as snoring) | 75.0 % |
| other sounds | 98.5 % |
| **macro average** | **91.3 %** |

Replacing ESC-50: on this freely licensed benchmark the old fusion model (trained on ESC-50) reaches
89.7 % (5 classes, mumbling counted as speech), the new one trained only on free data 91.0 %.
The free clips (FSD50K/Freesound) are more varied than ESC-50, so the numbers are lower than the
earlier internal ESC-50 benchmark (97.4 %) – they are the more realistic estimate.

## Whisper word error rate (German, 20 speakers)
| Model | clear | quiet | muffled | s/clip (PC) |
|---|---|---|---|---|
| small q5_1 | 12.6 % | 14.4 % | 40.8 % | 1.4 |
| large-v3-turbo q5_0 (**used**) | 6.9 % | 8.6 % | 19.9 % | 6.2 |
| large-v3-turbo q8_0 | 7.3 % | 8.8 % | 18.9 % | 4.9 |
| large-v3 q5_0 | 6.5 % | 6.0 % | 15.5 % | 8.0 |

## Limits
- Mumbling is synthetic; real sleep-talk differs. Snoring clips are real recordings, but acted
  snoring while awake may sound different.
- Weakest: breathing vs. snoring and sneezing vs. coughing. Real nights (diagnostics export) are the
  best data to improve them.
- Speed on phones: see NIGHT_RELIABILITY.md.
