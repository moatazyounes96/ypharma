# Dose rules written and held

Rules that are ready but deliberately not in the database, because they need the owner's approval or
a decision before they can print. Nothing here is live.

## Pregabalin: generalised anxiety disorder (held 2026-12-08)

Pregabalin's seven approved rules cover diabetic peripheral neuropathy, post-herpetic neuralgia,
spinal injury pain, fibromyalgia, adult seizures and (until 0004) paediatric seizures. None of them
covers generalised anxiety disorder, which the Egyptian leaflets do give.

The rule, as it would be written:

- ingredient: pregabalin, oral, adult, age floor 18 years
- indication: Generalised anxiety disorder, adults (`generalised_anxiety`)
- dose: 150 mg to 600 mg a day in two or three divided doses, maximum 600 mg a day
- titration: start 150 mg a day, 300 mg a day after 1 week, 450 mg a day after another week,
  maximum 600 mg a day after another week, with the need for treatment reviewed regularly
- kidney impairment: the label's creatinine clearance table governs; the calculator does not
  compute a creatinine clearance adjustment
- sources, two Egyptian publishers:
  - Irenypathic, catalogue row 3073: "The dose range is 150 to 600 mg per day in two or three
    divided doses. The need for treatment should be reviewed regularly. Pregabalin treatment can
    start at 150 mg per day."
  - Hexgabalin, catalogue row 3131: "Generalised anxiety disorder. The dose range is 150 to 600 mg
    a day, given in two or three divided doses. The need for treatment should be checked again at
    regular intervals. Pregabalin treatment can start at 150 mg a day."

Why it is held: pregabalin's ingredient approval covers the rules he approved on 2026-12-07. Adding
a rule flips the ingredient gate to pending, so the whole ingredient stops printing until he
approves the new rule. It goes in with the re-sourcing batch for pregabalin, not on its own.

## Ingredients whose Egyptian leaflets give only a combination product

Empty so far. A combination product does not justify a single-ingredient rule; those ingredients get
listed here and left uncovered until a single-ingredient Egyptian leaflet is found.

## Pregabalin: what the re-sourcing pass found (2026-12-08, analysis only, nothing changed)

Live rules and their sources: 259 diabetic peripheral neuropathy, 260 post-herpetic neuralgia,
261 adult seizures, 264 fibromyalgia, 265 spinal injury pain, all approved and all sourced from
DailyMed (US). 262 and 263, the two paediatric seizure rules, are pending since migration 0004.

Egyptian leaflets read: Irenypathic catalogue row 3073 and Hexgabalin catalogue row 3131. Both give
neuropathic pain 150 to 600 mg a day in two or three divided doses, start 150 mg, up to 300 mg after
3 to 7 days, maximum 600 mg a day. Epilepsy: start 150 mg, 300 mg after 1 week, maximum 600 mg.
Generalised anxiety disorder: 150 to 600 mg a day, titrated to a maximum of 600 mg.

Against the live rules:

- 261 adult seizures, 150 to 600 mg a day: same range as the Egyptian leaflets. Confirmable, and if
  the rule text is byte-identical the approval carries forward.
- 259 diabetic peripheral neuropathy: the US rule caps at 300 mg a day (100 mg three times a day).
  The Egyptian leaflets give up to 600 mg a day for neuropathic pain and do not separate diabetic
  neuropathy. That is a contradiction, and the Egyptian figure wins, so the rule has to change and
  therefore goes dark until the owner reviews it.
- 260 post-herpetic neuralgia: the US rule gives 150 to 300 mg a day (75 to 150 mg twice a day). Same
  contradiction as 259, same consequence.
- 264 fibromyalgia and 265 spinal injury pain: neither Egyptian leaflet names these indications. That
  is absence, not contradiction, so those rules keep their US source and their approval; the screen
  must show the US publisher so the difference is visible.
- The anxiety regimen is still held, see above.

Consequence to plan for: confirming 261 while correcting 259 and 260 leaves pregabalin with pending
rules, and the ingredient gate blocks the whole ingredient until the owner approves the corrected
numbers. So pregabalin goes dark either way in this pass; the only question is whether the owner sees
the corrected 600 mg ceiling first.

## Single-document rules that stay live

- Meloxicam suppository, rule 353, 15 mg once a day with a 7.5 mg option and a 15 mg daily maximum. Two catalogue
  rows state it (1755 and Mexicam, row 79811) but the two texts are word for word identical, so they are two
  registrations of one text rather than two independent documents. I looked for a third, differently worded Egyptian
  suppository label and did not find one: Medexaflam (row 4613) carries no dosing text, and Anti Cox II (row 68968)
  states the oral 7.5 to 15 mg range "by mouth" on a suppository product, which is not a suppository statement.
  The rule stays live because the Egyptian label does state the dose. It needs one genuinely independent suppository
  label to become a two-document rule.
