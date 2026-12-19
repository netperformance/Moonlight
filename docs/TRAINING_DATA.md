# Training and evaluation data

The sound fusion model (`app/src/main/assets/event_lr.json`) and the benchmark use only freely licensed audio.
No audio is stored in this repository; `tools/eval/fetch_free.py` and `fetch_extra.py` download it again.

| Source | Use | License |
|---|---|---|
| FSD50K (Fonseca et al., 2022), via Freesound | cough, sneeze, breathing, laughter, everyday sounds | per clip: only CC0 1.0 or CC BY 3.0/4.0 used |
| Freesound (public search, previews) | snoring | per clip: only CC0 1.0 or CC BY |
| Multilingual LibriSpeech, German test split (Pratap et al., 2020) | speech | CC BY 4.0 |

Clips used: 644 (267× CC BY 3.0, 377× CC0 1.0).

## Attribution (CC BY clips)

| Sound | Author | License | Link |
|---|---|---|---|
| Snoring.aiff (atmen) | Brotherprovisional | CC BY 3.0 | https://freesound.org/s/53444/ |
| Snoring_Female.wav (atmen) | Cell31_Sound_Productions | CC BY 3.0 | https://freesound.org/s/376925/ |
| 5.43 meeuw.mp3 (atmen) | Charel Sytze | CC BY 3.0 | https://freesound.org/s/22919/ |
| Zipper (atmen) | daenerys | CC BY 3.0 | https://freesound.org/s/260710/ |
| sniffing.wav (atmen) | erikschenkel | CC BY 3.0 | https://freesound.org/s/257919/ |
| breathe in (2).wav (atmen) | FreqMan | CC BY 3.0 | https://freesound.org/s/42919/ |
| Pant3.wav (atmen) | GB01 | CC BY 3.0 | https://freesound.org/s/152817/ |
| Monster breathing 2 (atmen) | giddster | CC BY 3.0 | https://freesound.org/s/400150/ |
| breathing_heavy.wav (atmen) | GlennM | CC BY 3.0 | https://freesound.org/s/386530/ |
| 107_snurken.aif (atmen) | Greencouch | CC BY 3.0 | https://freesound.org/s/124795/ |
| 03_dictator_inademing.aif (atmen) | Greencouch | CC BY 3.0 | https://freesound.org/s/124788/ |
| 05_dictator_inademing.aif (atmen) | Greencouch | CC BY 3.0 | https://freesound.org/s/124791/ |
| heavy breathing into panicky breathing.wav (atmen) | kgatto | CC BY 3.0 | https://freesound.org/s/240268/ |
| harmonica.wav (atmen) | kklab5050 | CC BY 3.0 | https://freesound.org/s/120066/ |
| woman-taking-shuddering-breath.wav (atmen) | kscanlon | CC BY 3.0 | https://freesound.org/s/66542/ |
| WakingUp1.wav (atmen) | KuoShu | CC BY 3.0 | https://freesound.org/s/345180/ |
| insparation.wav (atmen) | laurent | CC BY 3.0 | https://freesound.org/s/21113/ |
| Snores / Ronquidos (atmen) | lebosqui | CC BY 3.0 | https://freesound.org/s/151255/ |
| Breath_Scared_00.wav (atmen) | LittleRobotSoundFactory | CC BY 3.0 | https://freesound.org/s/270508/ |
| Breath_Scared_13.wav (atmen) | LittleRobotSoundFactory | CC BY 3.0 | https://freesound.org/s/270498/ |
| Breath_Scared_16.wav (atmen) | LittleRobotSoundFactory | CC BY 3.0 | https://freesound.org/s/270501/ |
| Breath_Scared_06.wav (atmen) | LittleRobotSoundFactory | CC BY 3.0 | https://freesound.org/s/270510/ |
| Breath_Scared_18.wav (atmen) | LittleRobotSoundFactory | CC BY 3.0 | https://freesound.org/s/270496/ |
| Gasp Accumulate.aif (atmen) | lsprice | CC BY 3.0 | https://freesound.org/s/27896/ |
| נשימות של תינוקת במיטה.3gp.mp3 (atmen) | m3fuss | CC BY 3.0 | https://freesound.org/s/179405/ |
| Heaving Breathing.aif (atmen) | MAJ061785 | CC BY 3.0 | https://freesound.org/s/85536/ |
| Heavy_Breathing_2.wav (atmen) | meroleroman7 | CC BY 3.0 | https://freesound.org/s/323447/ |
| exhausting foot steps in grass (atmen) | michaelkoehler | CC BY 3.0 | https://freesound.org/s/191520/ |
| exhale 2.wav (atmen) | mickmon | CC BY 3.0 | https://freesound.org/s/176866/ |
| Zombie 02 (atmen) | missozzy | CC BY 3.0 | https://freesound.org/s/169825/ |
| Int-HeavyBreathing.WAV (atmen) | n_audioman | CC BY 3.0 | https://freesound.org/s/294455/ |
| breath1.wav (atmen) | neonaeon | CC BY 3.0 | https://freesound.org/s/16569/ |
| HeavyBreathing03.wav (atmen) | Otakua | CC BY 3.0 | https://freesound.org/s/217967/ |
| Female Breathing Heavily (2) (atmen) | OwlStorm | CC BY 3.0 | https://freesound.org/s/151215/ |
| MaleSnore_Raw_bip.wav (atmen) | passAirmangrace | CC BY 3.0 | https://freesound.org/s/340893/ |
| Inhale Exhale (atmen) | qubodup | CC BY 3.0 | https://freesound.org/s/219590/ |
| Dying Breath (atmen) | qubodup | CC BY 3.0 | https://freesound.org/s/169747/ |
| Snoring 5 (atmen) | sankalp | CC BY 3.0 | https://freesound.org/s/180339/ |
| breath2.ogg (atmen) | smcameron | CC BY 3.0 | https://freesound.org/s/50774/ |
| fast_breath1.ogg (atmen) | smcameron | CC BY 3.0 | https://freesound.org/s/50778/ |
| breathe.aiff (atmen) | Staile | CC BY 3.0 | https://freesound.org/s/26335/ |
| wind_monster01.mp3 (atmen) | Taira Komori | CC BY 3.0 | https://freesound.org/s/211707/ |
| Running through the forest (atmen) | taurindb | CC BY 3.0 | https://freesound.org/s/136052/ |
| BEARBreath_06.wav (atmen) | tberger2168 | CC BY 3.0 | https://freesound.org/s/416854/ |
| breaths_solo9.aif (atmen) | thanvannispen | CC BY 3.0 | https://freesound.org/s/36402/ |
| breaths_solo4.aif (atmen) | thanvannispen | CC BY 3.0 | https://freesound.org/s/36397/ |
| breaths_solo3.aif (atmen) | thanvannispen | CC BY 3.0 | https://freesound.org/s/36396/ |
| breath_group_shocked1.aif (atmen) | thanvannispen | CC BY 3.0 | https://freesound.org/s/30022/ |
| Heavy Breathing4 (atmen) | theshaggyfreak | CC BY 3.0 | https://freesound.org/s/316944/ |
| Surprise Breath1 (atmen) | theshaggyfreak | CC BY 3.0 | https://freesound.org/s/316948/ |
| PINCON_Pauline_2015_2016_transformation.wav (atmen) | univ_lyon3 | CC BY 3.0 | https://freesound.org/s/324433/ |
| Snoring.wav (atmen) | xtrgamr | CC BY 3.0 | https://freesound.org/s/257810/ |
| dying coughs (husten) | 11linda | CC BY 3.0 | https://freesound.org/s/326891/ |
| cough.wav (husten) | BiblicalBricksProductions | CC BY 3.0 | https://freesound.org/s/196142/ |
| Coughing.wav (husten) | BIGTexan7213 | CC BY 3.0 | https://freesound.org/s/178997/ |
| leprecough.aif (husten) | bugfish | CC BY 3.0 | https://freesound.org/s/155591/ |
| Cough.mp3 (husten) | CelesteOminous | CC BY 3.0 | https://freesound.org/s/211524/ |
| Man Coughing.wav (husten) | Chubbers1995 | CC BY 3.0 | https://freesound.org/s/344632/ |
| Man eating.wav (husten) | cmusounddesign | CC BY 3.0 | https://freesound.org/s/84690/ |
| cough.wav (husten) | cmusounddesign | CC BY 3.0 | https://freesound.org/s/84695/ |
| sunshinesongwithcoughing.wav (husten) | cullenmarie | CC BY 3.0 | https://freesound.org/s/263935/ |
| delphiz COUGH LOOP COMBI #120 [ DEMO ].WAV (husten) | delphidebrain | CC BY 3.0 | https://freesound.org/s/39878/ |
| Man cough (husten) | dersuperanton | CC BY 3.0 | https://freesound.org/s/433639/ |
| Cough slightly clear throat (husten) | dersuperanton | CC BY 3.0 | https://freesound.org/s/433640/ |
| 20081118.bad.cough.wav (husten) | dobroide | CC BY 3.0 | https://freesound.org/s/63752/ |
| 20100109.cough.02.wav (husten) | dobroide | CC BY 3.0 | https://freesound.org/s/87513/ |
| 20070128.cough.wav (husten) | dobroide | CC BY 3.0 | https://freesound.org/s/30091/ |
| 20100421.coughing.02.wav (husten) | dobroide | CC BY 3.0 | https://freesound.org/s/95531/ |
| 20100109.cough.00.wav (husten) | dobroide | CC BY 3.0 | https://freesound.org/s/87511/ |
| clearing throat.wav (husten) | drotzruhn | CC BY 3.0 | https://freesound.org/s/405205/ |
| coughing (husten) | Eelke | CC BY 3.0 | https://freesound.org/s/171542/ |
| cough14.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19116/ |
| cough1.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19111/ |
| cough2.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19117/ |
| cough5.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19120/ |
| cough12.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19114/ |
| cough3.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19118/ |
| cough4.aiff (husten) | Fratz | CC BY 3.0 | https://freesound.org/s/19119/ |
| SamGreaves-Cough-02 (husten) | GR3AVE5Y | CC BY 3.0 | https://freesound.org/s/159455/ |
| Whiny cough 1 (husten) | Huminaatio | CC BY 3.0 | https://freesound.org/s/267055/ |
| cough.wav (husten) | IFartInUrGeneralDirection | CC BY 3.0 | https://freesound.org/s/82717/ |
| Boy Cough 1 The first.mp3 (husten) | J.Zazvurek | CC BY 3.0 | https://freesound.org/s/45574/ |
| Girl Cough.mp3 (husten) | J.Zazvurek | CC BY 3.0 | https://freesound.org/s/45578/ |
| girl_coughing.mp3 (husten) | JollySea | CC BY 3.0 | https://freesound.org/s/30830/ |
| SW_Cough.flac (husten) | jppi_Stu | CC BY 3.0 | https://freesound.org/s/43481/ |
| coughing in church 01 130525_13.wav (husten) | klankbeeld | CC BY 3.0 | https://freesound.org/s/191337/ |
| Cough02.wav (husten) | LG | CC BY 3.0 | https://freesound.org/s/17168/ |
| Cough11.wav (husten) | LG | CC BY 3.0 | https://freesound.org/s/19803/ |
| Cough.mp3 (husten) | LittleRainySeasons | CC BY 3.0 | https://freesound.org/s/334051/ |
| Coughing 02.wav (husten) | michael_kur95 | CC BY 3.0 | https://freesound.org/s/342669/ |
| Coughing 01.wav (husten) | michael_kur95 | CC BY 3.0 | https://freesound.org/s/332989/ |
| Cough_08.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331060/ |
| Cough_05.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331057/ |
| Cough_02.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331052/ |
| Cough_10.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331063/ |
| Cough_11.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331065/ |
| Cough_03.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331059/ |
| Cough_07.wav (husten) | n_audioman | CC BY 3.0 | https://freesound.org/s/331061/ |
| moviecough.mp3 (husten) | NoiseCollector | CC BY 3.0 | https://freesound.org/s/73327/ |
| Cough (2) (husten) | OwlStorm | CC BY 3.0 | https://freesound.org/s/151212/ |
| Cough Female (husten) | OwlStorm | CC BY 3.0 | https://freesound.org/s/151213/ |
| dying cough.aif (husten) | Soulbuddy | CC BY 3.0 | https://freesound.org/s/399463/ |
| Coughing.wav (husten) | sportygurl37 | CC BY 3.0 | https://freesound.org/s/120213/ |
| Real Flu Chest Cold Coughing Male Middle Aged.MP3 (husten) | squeakyballoon | CC BY 3.0 | https://freesound.org/s/211197/ |
| Fireworks_2_Amsterdam_48_24.wav (husten) | Suz_Soundcreations | CC BY 3.0 | https://freesound.org/s/180532/ |
| choking.wav (husten) | TheMightyMoltar | CC BY 3.0 | https://freesound.org/s/155603/ |
| Cough.aif (husten) | timgormly | CC BY 3.0 | https://freesound.org/s/170960/ |
| Sickness 01:  cough (husten) | unfa | CC BY 3.0 | https://freesound.org/s/180042/ |
| Sickness 03:  cough + running nose (husten) | unfa | CC BY 3.0 | https://freesound.org/s/180043/ |
| Sickness 10: cough (husten) | unfa | CC BY 3.0 | https://freesound.org/s/180045/ |
| Cough Funny (husten) | unfa | CC BY 3.0 | https://freesound.org/s/177835/ |
| FX - tos 3.wav (husten) | vinjatovix | CC BY 3.0 | https://freesound.org/s/109639/ |
| marvie_cough1.flac (husten) | wjoojoo | CC BY 3.0 | https://freesound.org/s/254467/ |
| Cough (One Shot) (husten) | xDimebagx | CC BY 3.0 | https://freesound.org/s/195771/ |
| Coughing.wav (husten) | xtrgamr | CC BY 3.0 | https://freesound.org/s/257770/ |
| Coughing 2.wav (husten) | xtrgamr | CC BY 3.0 | https://freesound.org/s/257765/ |
| psycho laugh 1.wav (lachen) | FreqMan | CC BY 3.0 | https://freesound.org/s/42845/ |
| giggle (lachen) | Lomond | CC BY 3.0 | https://freesound.org/s/155942/ |
| Long Laugh 1 (lachen) | ryanconway | CC BY 3.0 | https://freesound.org/s/239576/ |
| Giggle 1.ogg (lachen) | silversatyr | CC BY 3.0 | https://freesound.org/s/333274/ |
| sneezing 1.wav (niesen) | AndreAngelo | CC BY 3.0 | https://freesound.org/s/246192/ |
| sneezing 2.wav (niesen) | AndreAngelo | CC BY 3.0 | https://freesound.org/s/246190/ |
| sneeze (niesen) | bigjoedrummer | CC BY 3.0 | https://freesound.org/s/128631/ |
| 0128 Sneeze_souvernirs.wav (niesen) | bmoreno | CC BY 3.0 | https://freesound.org/s/147948/ |
| Person Sneezing Sound Bit.wav (niesen) | chrisbrowne626 | CC BY 3.0 | https://freesound.org/s/201274/ |
| sneeze 1.wav (niesen) | erikschenkel | CC BY 3.0 | https://freesound.org/s/257921/ |
| sneeze 2.wav (niesen) | erikschenkel | CC BY 3.0 | https://freesound.org/s/257920/ |
| AMBULANZA.wav (niesen) | extrafonia | CC BY 3.0 | https://freesound.org/s/123085/ |
| sneeze.MP3 (niesen) | fliegermatze | CC BY 3.0 | https://freesound.org/s/187979/ |
| Sneeze (niesen) | goingnowhereeatingthings | CC BY 3.0 | https://freesound.org/s/382301/ |
| Sneeze_.wav (niesen) | HerbertBoland | CC BY 3.0 | https://freesound.org/s/29680/ |
| Sneeze, Single, E.wav (niesen) | InspectorJ | CC BY 3.0 | https://freesound.org/s/368801/ |
| Sneeze, Single, B.wav (niesen) | InspectorJ | CC BY 3.0 | https://freesound.org/s/368804/ |
| Sneeze, Single, A.wav (niesen) | InspectorJ | CC BY 3.0 | https://freesound.org/s/352177/ |
| Sneeze, Single, C.wav (niesen) | InspectorJ | CC BY 3.0 | https://freesound.org/s/368803/ |
| Sneeze, Single, D.wav (niesen) | InspectorJ | CC BY 3.0 | https://freesound.org/s/368802/ |
| atishoo.wav (niesen) | jeanorwin | CC BY 3.0 | https://freesound.org/s/109505/ |
| Sneezing - Gargling - 30 sec.wav (niesen) | joshenanigans | CC BY 3.0 | https://freesound.org/s/128893/ |
| Sneeze.mp3 (niesen) | LittleRainySeasons | CC BY 3.0 | https://freesound.org/s/342814/ |
| Sneeze.wav (niesen) | lostphosphene | CC BY 3.0 | https://freesound.org/s/250382/ |
| Female Sneezing -- Two Sneezes Spaced Out.WAV (niesen) | Ndheger | CC BY 3.0 | https://freesound.org/s/118104/ |
| ill_story.flac (niesen) | ondrosik | CC BY 3.0 | https://freesound.org/s/182095/ |
| sneeze (niesen) | pauliperez1999 | CC BY 3.0 | https://freesound.org/s/428775/ |
| male_sneeze.wav (niesen) | reinsamba | CC BY 3.0 | https://freesound.org/s/47274/ |
| baby_sneeze.wav (niesen) | reinsamba | CC BY 3.0 | https://freesound.org/s/47273/ |
| GREAT_SNEEZE.aif (niesen) | sbarncar | CC BY 3.0 | https://freesound.org/s/180924/ |
| Sneeze.wav (niesen) | Shapeshifter242 | CC BY 3.0 | https://freesound.org/s/148330/ |
| Sneeze.mp3 (niesen) | sjnewton | CC BY 3.0 | https://freesound.org/s/256570/ |
| Male Sneeze.wav (niesen) | Trogg | CC BY 3.0 | https://freesound.org/s/349902/ |
| sneeze2.wav (niesen) | uair01 | CC BY 3.0 | https://freesound.org/s/57774/ |
| sneeze.wav (niesen) | uair01 | CC BY 3.0 | https://freesound.org/s/57773/ |
| Sneeze Shot (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/185415/ |
| Distored Sneeze 1 (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/184436/ |
| Sneeze (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/180048/ |
| Funny Distorted Sneeze 2 (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/181217/ |
| Distored Sneeze 2 (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/184435/ |
| Short Sneeze (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/181225/ |
| Keyboard Sneeze (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/184434/ |
| Funny Distorted Sneeze (niesen) | unfa | CC BY 3.0 | https://freesound.org/s/179902/ |
| Sneezing (niesen) | vikuserro | CC BY 3.0 | https://freesound.org/s/341038/ |
| Westminster 02 bells sneeze.wav (niesen) | WIM | CC BY 3.0 | https://freesound.org/s/12675/ |
| hatsjoe.wav (niesen) | WIM | CC BY 3.0 | https://freesound.org/s/26143/ |
| stan_baby_sneezing.flac (niesen) | wjoojoo | CC BY 3.0 | https://freesound.org/s/194533/ |
| Aivastus, nuha, mies / A man sniffing and sneezing, flu, cold, interior (niesen) | YleArkisto | CC BY 3.0 | https://freesound.org/s/322464/ |
| Theatre 3 hits (sonstiges) | Aiwha | CC BY 3.0 | https://freesound.org/s/190026/ |
| keys ringing.wav (sonstiges) | Anton | CC BY 3.0 | https://freesound.org/s/334/ |
| knocking GOOD_5.1 A.aif (sonstiges) | bcimmet | CC BY 3.0 | https://freesound.org/s/218989/ |
| knocking GOOD A_5.aif (sonstiges) | bcimmet | CC BY 3.0 | https://freesound.org/s/218988/ |
| Igor20B.wav (sonstiges) | be-steele | CC BY 3.0 | https://freesound.org/s/128033/ |
| Heavy_door_lock.wav (sonstiges) | beerbelly38 | CC BY 3.0 | https://freesound.org/s/197305/ |
| Grince Plac MiLg Hi-Lm 1a.aif (sonstiges) | beskhu | CC BY 3.0 | https://freesound.org/s/70375/ |
| Grince Arm LoStaccs 2a.aif (sonstiges) | beskhu | CC BY 3.0 | https://freesound.org/s/70350/ |
| Grince Plac #Cut.aif (sonstiges) | beskhu | CC BY 3.0 | https://freesound.org/s/70353/ |
| Grince Arm Lo Crt.aif (sonstiges) | beskhu | CC BY 3.0 | https://freesound.org/s/70342/ |
| Grince Plac MiLg Miaule 2.aif (sonstiges) | beskhu | CC BY 3.0 | https://freesound.org/s/70383/ |
| Grince Arm Lo-Lm Shy.aif (sonstiges) | beskhu | CC BY 3.0 | https://freesound.org/s/70343/ |
| Common Indian Toad (sonstiges) | Calcuttan | CC BY 3.0 | https://freesound.org/s/188768/ |
| Store_Crinkling Bag1.mp3 (sonstiges) | CGEffex | CC BY 3.0 | https://freesound.org/s/89578/ |
| donder 13.mp3 (sonstiges) | Charel Sytze | CC BY 3.0 | https://freesound.org/s/22937/ |
| 10donder03.mp3 (sonstiges) | Charel Sytze | CC BY 3.0 | https://freesound.org/s/37336/ |
| _jf Cat Purring.wav (sonstiges) | cmusounddesign | CC BY 3.0 | https://freesound.org/s/85163/ |
| Dog Begging.wav (sonstiges) | Coral_Island_Studios | CC BY 3.0 | https://freesound.org/s/277195/ |
| cupboard creak 3.flac (sonstiges) | Corsica_S | CC BY 3.0 | https://freesound.org/s/24244/ |
| creaky 06.wav (sonstiges) | Corsica_S | CC BY 3.0 | https://freesound.org/s/144450/ |
| Drawer-Wooden-Junk-Open-02.wav (sonstiges) | D W | CC BY 3.0 | https://freesound.org/s/152528/ |
| ringtone.wav (sonstiges) | davidferoli | CC BY 3.0 | https://freesound.org/s/186255/ |
| 20100327.clock.02.wav (sonstiges) | dobroide | CC BY 3.0 | https://freesound.org/s/93663/ |
| 20100421.dog.vs.cat.02.wav (sonstiges) | dobroide | CC BY 3.0 | https://freesound.org/s/95532/ |
| 20070628.mosquito.wav (sonstiges) | dobroide | CC BY 3.0 | https://freesound.org/s/36926/ |
| 20100109.stairs.00.wav (sonstiges) | dobroide | CC BY 3.0 | https://freesound.org/s/87518/ |
| 20070824.dog.panting.wav (sonstiges) | dobroide | CC BY 3.0 | https://freesound.org/s/39980/ |
| drawer opening and closing.wav (sonstiges) | EmmaB19 | CC BY 3.0 | https://freesound.org/s/367179/ |
| garden-crickets.flac (sonstiges) | Erdie | CC BY 3.0 | https://freesound.org/s/22682/ |
| Crickets Loop (sonstiges) | everythingsounds | CC BY 3.0 | https://freesound.org/s/201212/ |
| zipperheavy.wav (sonstiges) | fastson | CC BY 3.0 | https://freesound.org/s/51207/ |
| Typing loop (sonstiges) | flarn2006 | CC BY 3.0 | https://freesound.org/s/145492/ |
| NYC_birds_7.14.2013.wav (sonstiges) | flcellogrl | CC BY 3.0 | https://freesound.org/s/194780/ |
| Rolling drawer open/close (sonstiges) | freemaster2 | CC BY 3.0 | https://freesound.org/s/237397/ |
| lamaze toys made of a crinkly material (sonstiges) | ginacollecchia | CC BY 3.0 | https://freesound.org/s/208662/ |
| large_doorbell.wav (sonstiges) | gregswinford | CC BY 3.0 | https://freesound.org/s/70102/ |
| CatPurring2.wav (sonstiges) | HerbertBoland | CC BY 3.0 | https://freesound.org/s/29676/ |
| Princess Island Park Construction Part 3 (sonstiges) | IESP | CC BY 3.0 | https://freesound.org/s/339927/ |
| Skylark.WAV (sonstiges) | inchadney | CC BY 3.0 | https://freesound.org/s/152338/ |
| Greenfinch.wav (sonstiges) | insdali | CC BY 3.0 | https://freesound.org/s/231935/ |
| mallarenga_emplomellada_1_ed.wav (sonstiges) | insdali | CC BY 3.0 | https://freesound.org/s/231919/ |
| Dogs barking 5 (sonstiges) | Jagadamba | CC BY 3.0 | https://freesound.org/s/387690/ |
| Alarm 1 (sonstiges) | JarAxe | CC BY 3.0 | https://freesound.org/s/204426/ |
| walking_on_a_wooden_bridge.wav (sonstiges) | joedeshon | CC BY 3.0 | https://freesound.org/s/78369/ |
| alarm_clock_ringing_01.wav (sonstiges) | joedeshon | CC BY 3.0 | https://freesound.org/s/78562/ |
| Cat Meow.wav (sonstiges) | kklab5050 | CC BY 3.0 | https://freesound.org/s/120017/ |
| Footsteps_Grass.wav (sonstiges) | kMoon | CC BY 3.0 | https://freesound.org/s/167157/ |
| Computer_Keyboard_Spacebar.wav (sonstiges) | kwahmah_02 | CC BY 3.0 | https://freesound.org/s/246327/ |
| dialtone.wav (sonstiges) | kwahmah_02 | CC BY 3.0 | https://freesound.org/s/249513/ |
| Doorbell E (sonstiges) | kwahmah_02 | CC BY 3.0 | https://freesound.org/s/275571/ |
| Security_shoes_steps.wav (sonstiges) | laiaoreka | CC BY 3.0 | https://freesound.org/s/233383/ |
| Thunder 01.wav (sonstiges) | LG | CC BY 3.0 | https://freesound.org/s/74467/ |
| stereojerkybag1.wav (sonstiges) | luffy | CC BY 3.0 | https://freesound.org/s/18325/ |
| Bathroom.wav (sonstiges) | marlazaro | CC BY 3.0 | https://freesound.org/s/325093/ |
| klingelton7.wav (sonstiges) | matzka | CC BY 3.0 | https://freesound.org/s/77928/ |
| Drawer_close.wav (sonstiges) | MaxDemianAGL | CC BY 3.0 | https://freesound.org/s/183615/ |
| crumpling paper (sonstiges) | MeefBeef | CC BY 3.0 | https://freesound.org/s/333256/ |
| Rainplastic.wav (sonstiges) | mikaelfernstrom | CC BY 3.0 | https://freesound.org/s/68718/ |
| Toiletflushing.wav (sonstiges) | mikaelfernstrom | CC BY 3.0 | https://freesound.org/s/68733/ |
| Windtrees.wav (sonstiges) | mikaelfernstrom | CC BY 3.0 | https://freesound.org/s/68749/ |
| windchimes.wav (sonstiges) | morgantj | CC BY 3.0 | https://freesound.org/s/58385/ |
| truckgoingandstopping.mp3 (sonstiges) | morgantj | CC BY 3.0 | https://freesound.org/s/59677/ |
| Grasshoppers (sonstiges) | MrAuralization | CC BY 3.0 | https://freesound.org/s/195986/ |
| Footsteps_In_Sand 01.wav (sonstiges) | n_audioman | CC BY 3.0 | https://freesound.org/s/321841/ |
| DevilsLakeBugTracks.wav (sonstiges) | nicStage | CC BY 3.0 | https://freesound.org/s/60930/ |
| relative_quiet.wav (sonstiges) | NoiseCollector | CC BY 3.0 | https://freesound.org/s/69105/ |
| sewer.wav (sonstiges) | NoiseCollector | CC BY 3.0 | https://freesound.org/s/55169/ |
| Distant Thunder with Rain (1) (sonstiges) | Npeo | CC BY 3.0 | https://freesound.org/s/432846/ |
| R05_0273.mp3 (sonstiges) | Omar Alvarado | CC BY 3.0 | https://freesound.org/s/199688/ |
| Five_knocks_on_bathroom2_door.wav (sonstiges) | Omar Alvarado | CC BY 3.0 | https://freesound.org/s/182034/ |
| Rain.wav (sonstiges) | onym | CC BY 3.0 | https://freesound.org/s/74679/ |
| Retro_Alarm_01.wav (sonstiges) | orginaljun | CC BY 3.0 | https://freesound.org/s/404456/ |
| Dare12_2_handy.wav (sonstiges) | OSH37 | CC BY 3.0 | https://freesound.org/s/150985/ |
| Bike Bell(Edited).WAV (sonstiges) | OTBTechno | CC BY 3.0 | https://freesound.org/s/152595/ |
| Cars.wav (sonstiges) | Percy Duke | CC BY 3.0 | https://freesound.org/s/25908/ |
| Grandfather Clock Tick.mp3 (sonstiges) | Percy Duke | CC BY 3.0 | https://freesound.org/s/27148/ |
| drip2.wav (sonstiges) | PhreaKsAccount | CC BY 3.0 | https://freesound.org/s/46268/ |
| marimba descending.WAV (sonstiges) | pogmothoin | CC BY 3.0 | https://freesound.org/s/401721/ |
| traffic_i.wav (sonstiges) | rastataper | CC BY 3.0 | https://freesound.org/s/56170/ |
| Golpe de puerta.wav (sonstiges) | renatofarabeuf | CC BY 3.0 | https://freesound.org/s/232668/ |
| rbh thunder_04 Distorted.wav (sonstiges) | RHumphries | CC BY 3.0 | https://freesound.org/s/2526/ |
| Robinet rapide.aif (sonstiges) | roubignolle | CC BY 3.0 | https://freesound.org/s/36554/ |
| Crumpling Paper (sonstiges) | RuonVNiekerk | CC BY 3.0 | https://freesound.org/s/327918/ |
| PALM BIRD CHIRP 001.wav (sonstiges) | sandyrb | CC BY 3.0 | https://freesound.org/s/156373/ |
| toilet flush.flac (sonstiges) | secretmojo | CC BY 3.0 | https://freesound.org/s/223887/ |
| old clock.wav (sonstiges) | Sempoo | CC BY 3.0 | https://freesound.org/s/380760/ |
| dooropen.wav (sonstiges) | Sergenious | CC BY 3.0 | https://freesound.org/s/55825/ |
| crickets and  faraway thunderstorm.wav (sonstiges) | Silentwaves | CC BY 3.0 | https://freesound.org/s/244505/ |
| 3-tone chime.wav (sonstiges) | skowm001 | CC BY 3.0 | https://freesound.org/s/268074/ |
| file0544 metal cabinet door.mp3 (sonstiges) | smokeyvw | CC BY 3.0 | https://freesound.org/s/85297/ |
| Renault Master F3500 dCi135 Exterior Passby Slow Speed Low RPM Mono Follow.wav (sonstiges) | Soundholder | CC BY 3.0 | https://freesound.org/s/425850/ |
| BMW 114i E87 Exterior Passby Fast Mono.wav (sonstiges) | Soundholder | CC BY 3.0 | https://freesound.org/s/425492/ |
| Xylophone1 Basic (sonstiges) | SpiceProgram | CC BY 3.0 | https://freesound.org/s/399198/ |
| Very quick typing.wav (sonstiges) | starinatwalls | CC BY 3.0 | https://freesound.org/s/331158/ |
| thunder1.mp3 (sonstiges) | Taira Komori | CC BY 3.0 | https://freesound.org/s/213028/ |
| postcards-49GR-the-barba.wav (sonstiges) | thecityrings | CC BY 3.0 | https://freesound.org/s/237844/ |
| notification2-freesound.wav (sonstiges) | Thoribass | CC BY 3.0 | https://freesound.org/s/254819/ |
| ginger4.wav (sonstiges) | tomc1985 | CC BY 3.0 | https://freesound.org/s/84662/ |
| locking and unlocking the door.wav (sonstiges) | Tomlija | CC BY 3.0 | https://freesound.org/s/98944/ |
| phone ringing.wav (sonstiges) | Tomlija | CC BY 3.0 | https://freesound.org/s/98023/ |
| Drawers: In the Kitchen (sonstiges) | ultradust | CC BY 3.0 | https://freesound.org/s/167171/ |
| crickets_chirping_silence.mp3 (sonstiges) | vtkproductions.com | CC BY 3.0 | https://freesound.org/s/39436/ |
| Plastic bag crumple (sonstiges) | Woodylein | CC BY 3.0 | https://freesound.org/s/149818/ |

Multilingual LibriSpeech: V. Pratap, Q. Xu, A. Sriram, G. Synnaeve, R. Collobert, *MLS: A Large-Scale Multilingual Dataset for Speech Research*, Interspeech 2020, CC BY 4.0.
FSD50K: E. Fonseca, X. Favory, J. Pons, F. Font, X. Serra, *FSD50K: An Open Dataset of Human-Labeled Sound Events*, IEEE/ACM TASLP 2022.
