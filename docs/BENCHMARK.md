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

## Whisper word error rate (German, 40 speakers) and speed on the phone
`tools/eval/wer_test.py <model> 40`; phone: one 5-s German sentence on a Dimensity 9400, greedy
decoding like the app, `whisper-cli` via adb. "Efficiency cores" = 4 threads pinned to the 2.4 GHz
cores, which is where Android/HyperOS runs a background app.

| large-v3-turbo | clear | quiet | muffled | Size | Phone, all cores (8 threads) | Phone, efficiency cores |
|---|---|---|---|---|---|---|
| f16 (reference) | 6.5 % | 7.6 % | 17.1 % | 1.6 GB | 56 s | – |
| q8_0 (**used since 0.0.8**) | **6.5 %** | **6.9 %** | **17.0 %** | 874 MB | **15 s** | **25 s** |
| q6_k | 7.0 % | 6.7 % | 17.3 % | 680 MB | 14 s | 31 s |
| q5_0 (used until 0.0.7) | 6.7 % | 7.0 % | 18.2 % | 574 MB | 19–29 s | 82 s |
| q4_0 | 7.2 % | 7.3 % | 18.7 % | 474 MB | 12 s | 18 s |

q8_0 is as accurate as the original model and 2–3× faster than q5_0: ggml has direct dot-product
kernels for 8-bit weights, while 5-bit weights must be unpacked first. q4_0 would be even faster,
but loses about half a percentage point – quality comes first. Decoding with 8 threads and beam
search (whisper-cli's default) costs 30 s extra; the app decodes greedily (0.3 s).

Small model for the provisional text (40 speakers): q5_1 (**used**) 11.0 / 13.9 / 38.9 %, 4.3 s on
the phone; q4_0 11.9 / 15.7 / 40.8 %, 1.9 s. The provisional text is replaced by the accurate one
after ~15 s, but q5_1 stays for its better quality. q4_0 files: `tools/eval/quantize_q4_0.py`
(byte-identical to whisper.cpp's quantizer).

Earlier measurement with 20 speakers: small q5_1 12.6 / 14.4 / 40.8 %, large-v3 q5_0 6.5 / 6.0 / 15.5 %.

## Limits
- Mumbling is synthetic; real sleep-talk differs. Snoring clips are real recordings, but acted
  snoring while awake may sound different.
- Weakest: breathing vs. snoring and sneezing vs. coughing. Real nights (diagnostics export) are the
  best data to improve them.
- Speed on phones: see NIGHT_RELIABILITY.md.
