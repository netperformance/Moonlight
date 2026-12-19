import numpy as np
SPEECH = ["Speech", "Child speech, kid speaking", "Conversation", "Narration, monologue", "Babbling",
  "Whispering", "Male speech, man speaking", "Female speech, woman speaking", "Shout", "Yell", "Bellow",
  "Mumble" ]
LAUGH = ["Laughter", "Giggle", "Snicker", "Belly laugh", "Chuckle, chortle", "Baby laughter"]
SNORE = ["Snoring", "Snort"]
BREATH = ["Breathing", "Gasp", "Pant", "Wheeze"]
COUGH = ["Cough", "Throat clearing"]
SNEEZE = ["Sneeze"]
GROUPS = {"sprechen": SPEECH, "schnarchen": SNORE, "husten": COUGH, "niesen": SNEEZE, "atmen": BREATH, "lachen": LAUGH}
def group_idx(labels):
    idx = {}
    for g, names in GROUPS.items():
        idx[g] = [labels.index(n) for n in names if n in labels]
    return idx
