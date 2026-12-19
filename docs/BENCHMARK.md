# Recognition benchmark

Tools: `tools/eval` (Python 3.12). Data are **not** in the repository.

## Data
- 472 clips, each embedded like an app segment (pre-roll, 3 s tail, room noise).
- ESC-50 (CC BY-NC 3.0): 40 × snoring, coughing, sneezing, breathing; 126 everyday/night sounds.
- Multilingual LibriSpeech German test (CC BY 4.0): 60 speakers × {normal, 25 dB quieter, muffled = low-pass 400 Hz + quiet + noise}.
- Evaluation with 5-fold cross-validation (the fusion model never sees its test clips).

## Result (correct per category)
| Truth | Prototype 0.0.1 | v2 (0.0.3) |
|---|---|---|
| speech | 100 % | 98.3 % |
| speech, quiet | 100 % | 98.3 % |
| mumbling (synthetic) | 0 % | 100 % |
| snoring | 95.0 % | 97.5 % |
| coughing | 85.0 % | 100 % |
| sneezing | 60.0 % | 92.5 % |
| breathing (must not count as snoring) | 30.0 % | 95.0 % |
| other sounds | 96.0 % | 97.6 % |
| **macro average** | **70.8 %** | **97.4 %** |

## Whisper word error rate (German, 20 speakers)
| Model | clear | quiet | muffled | s/clip (PC) |
|---|---|---|---|---|
| small q5_1 | 12.6 % | 14.4 % | 40.8 % | 1.4 |
| large-v3-turbo q5_0 (**used**) | 6.9 % | 8.6 % | 19.9 % | 6.2 |
| large-v3-turbo q8_0 | 7.3 % | 8.8 % | 18.9 % | 4.9 |
| large-v3 q5_0 | 6.5 % | 6.0 % | 15.5 % | 8.0 |

## Limits
- Mumbling is synthetic; real sleep-talk differs. Snoring clips are real, but acted snoring
  while awake may sound different.
- Speed on phones has not been measured yet.
- The fusion layer is trained on ESC-50 (non-commercial license) – see docs/REVIEW.md B3.
