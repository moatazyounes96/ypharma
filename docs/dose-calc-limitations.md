# Rules the calculator cannot qualify

(Updated 06:08 on 2026-12-08 with this morning's decisions and the database guard that blocks two of them.)

Known limits of the dose calculator as of 2026-12-08. Each one is a case where the label says something the app has no way to ask about, so the caveat lives in the rule's own note and here. This list is for the pharmacist to see as a limitation of the feature, not as a gap we are hiding.

1. **Bisoprolol, hypertension with hepatic or renal impairment (rule 294).** The rule keeps the general 20 mg ceiling. Both the Egyptian leaflet and the UK SmPC cap the dose at 10 mg once daily in severe impairment (creatinine clearance under 20 ml/min, or severe hepatic disorders). The app cannot ask about renal function, so the 10 mg cap is only in the note.
2. **Cefotaxime, moderate to severe infection (rule 310).** The rule now follows the Egyptian leaflet: 1 g every 12 hours for mild to moderate infection, and up to 12 g a day in three or four divided doses for severe infection. The earlier 8-hourly wording was removed on 2026-12-08 because it disagreed with the leaflet. What the app still cannot do is vary the interval by severity, so the printed dose is the mild to moderate schedule with the severe range in the note.
3. **Metformin, adults (rule 298).** Ceiling is the Egyptian 3 g a day. The UK SmPC caps 2 g and the US label 2,550 mg; the Egyptian leaflet itself lists doses above 2 g a day as a lactic-acidosis risk factor, especially with renal impairment. eGFR-based dose limits are not modelled at all.
4. **Atomoxetine, children up to 70 kg (rule 300).** The rule titrates after 3 days. Egyptian leaflets say both 3 and 7 days; the UK label says a minimum of 7. The 1.4 mg/kg ceiling sits below the 1.8 mg/kg the UK label leaves unevaluated.
5. **Tadalafil, once daily (rule 289).** The rule starts at 2.5 mg and titrates up, as the US label does. The UK label starts at 5 mg and reduces to 2.5 mg if needed. Same two strengths, opposite direction.
6. **Paracetamol, children (rule 329).** Doses by weight (15 mg/kg). Several Egyptian leaflets dose by age band instead, and the rule cannot serve both shapes. A single dose is capped at the adult 1 g because a mg/kg rule with no ceiling overshoots for a heavy child.
7. **Ibuprofen, children (rules 186 to 188).** Live at the Egyptian 20 mg/kg a day for pain and fever, from two Egyptian products from different manufacturers; the 30 to 40 mg/kg a day juvenile arthritis prescription range is named in the note so it is not read as the OTC dose. The three child rules were unified at 5 mg/kg per dose, because a 10 mg/kg per dose cannot sit under a 20 mg/kg a day ceiling.
8. **Ketoprofen (rules 330 and 331 live; 248 and 249 still pending).** Two rules are now bound by unit strength: the 25 mg tablet at 75 mg a day (two Egyptian leaflets) and the 200 mg prolonged-release tablet at 100 to 200 mg once daily with a 200 mg ceiling (two Egyptian leaflets). The remaining two rules, which allow up to 300 mg a day, are not yet bound to a strength; The Egyptian labels differ by strength and form: 25 mg tablets cap 75 mg a day (rows 410, 1594), capsules allow up to 300 mg a day (rows 876, 877), and the prolonged-release 100 to 200 mg tablet is once daily with a 200 mg ceiling (rows 69, 1347). Decided 06:07: three rules bound by unit strength instead of one oral_solid rule, so each group carries its own ceiling, and a product whose printed strength falls between the groups shows no reviewed rule rather than the nearest number.
9. **Vonoprazan, heartburn in non-erosive reflux disease (rule 292).** Live at 10 mg once daily for 4 weeks from two Egyptian labels from different brands (Tavoniza and Vonopravin). The indication is not labelled in the US or the UK, so both sources are Egyptian.
10. **Aripiprazole, adjunct in depression (rule 272).** Adjunctive depression treatment is a US-only indication. The Egyptian and UK labels do not carry it; the rule rests on the US label with the drugs.com cross-check.


## Additions 06:10 on 2026-12-08

11. **Ketoprofen 50 and 75 mg (rules 248 and 249, held).** The 300 mg a day capsule rules are held because the catalogue's form string cannot separate capsules from tablets: every solid ketoprofen row reads "tablet", capsules included, and the dose map carries no product names. Nineteen products stay dark rather than have a 300 mg ceiling bound to a strength on an assumption.
12. **Pantoprazole, children 5 years and older (rules 308 and 309, held).** Every Egyptian pantoprazole leaflet in the catalogue says the tablets are not advised below 12 years; the only paediatric dosing text in the catalogue is a translated US label (20 mg for 15 to under 40 kg, 40 mg from 40 kg). Superseded at 06:13: both rules were deleted, so pantoprazole is adult-only and live (item 15).
13. **Famotidine, children, closed.** Superseded at 06:13 on 2026-12-08: all five paediatric rules (210, 211, 229, 230, 231) were deleted. The Egyptian famotidine leaflets in the catalogue are adult-only (40 mg at bedtime, 20 mg maintenance) and the paediatric doses were weight-based US label figures with no Egyptian counterpart. Famotidine is now adult-only on two Egyptian labels (rules 334 and 335).
14. **Dexamethasone, oral (rules 314 and 315, held).** The dexamethasone leaflet the catalogue carries for these products is an injection leaflet copied from a US DailyMed record, and most dexamethasone products in the catalogue are eye, ear, topical or injection forms. No Egyptian oral dexamethasone label was found for the 0.75 to 9 mg a day range.


## Additions 06:13 on 2026-12-08

15. **Pantoprazole, children, closed (rules 308 and 309 deleted).** Every Egyptian pantoprazole leaflet in the catalogue says the tablets are not advised below 12 years and the only paediatric text was a translated US label, so the two paediatric rules were deleted. Pantoprazole is now adult-only: 2 of 2 rules approved and live.
16. **Famotidine, now adult-only and live (rules 334 and 335).** 40 mg once daily at bedtime for healing, 20 mg once daily at bedtime as maintenance, from two Egyptian labels from different trade names (Famotin row 1941, Gastrodomina row 2126) with Antodine 20 mg (row 2274) on the maintenance rule. Zollinger-Ellison syndrome (20 mg every 6 hours, titrated) is not covered, and no paediatric famotidine dose is offered because no Egyptian label gives one.
17. **Paracetamol, adults, ceiling is 4,000 mg a day (rules 184 and 185, set 06:15 on 2026-12-08).** Four Egyptian 500 mg labels print 8 tablets in 24 hours, which is 4 g (Abimol row 532, Cetal row 1667, Temporal row 869, Abimol Extra row 1874), and those four carry the rule. Two Egyptian labels print a lower ceiling of 3,000 mg in 24 hours (catalogue rows 831 and 1814); they are the exception, and a pharmacist holding one of those two products will see 4 g here. UK practice prints 4 g as well, which is noted in the rule and is not used as a source. The US over-the-counter caplet text that first carried this rule is retired.
18. **How a closed ingredient is marked.** In the approval table, ingredients with no approval carry the marker `not_approved` instead of a person's name or the words "pending review", so nothing that checks only for a non-empty value can read them as approved. The app's own gate still requires the approved rule count to equal the rule count.

19. **What a failing check means.** The acceptance check "no product of an unapproved ingredient can reach a number" reports any ingredient whose rule set is partly approved, so it names famotidine and ketoprofen whenever part of their rules are approved. That is a property of the check, not a leak: the app's own gate refuses the ingredient and nothing prints. Read a failing run as a live bug only when a number appears for an ingredient the gate refuses.

20. Egyptian leaflets can disagree with each other on the same drug. Rosuvastatin's paediatric
    heterozygous familial hypercholesterolaemia age floor is 8 years on the Crestor catalogue leaflet
    (row 1043), 6 to 9 years for the 5 to 10 mg band on Vastasiero (row 22), and "not recommended
    under 10 years" on Cholerose (row 3056); the homozygous familial hypercholesterolaemia floor is
    7 years on Crestor and 6 to 17 years on Vastasiero. Each rule keeps the floor its primary source
    states and the calculator does not reconcile the three. Where a prescriber needs the exact floor
    for a child, the leaflet, not this app, decides.

21. Supplement and nutrient products are outside the calculator on purpose. The uncovered total is
    20,370 drug product-ingredient rows including supplement-like ingredients (vitamins, minerals,
    iron, digestive enzymes and similar) and 16,340 without them. Those products are left uncovered
    rather than dosed by a medicine calculator.

22. **Aciclovir (intravenous, children) is dark.** The rule is 10 mg/kg every 8 hours for 7 days for
mucocutaneous herpes simplex in an immunocompromised child under 12, taken from the US label. The
Egyptian injection leaflets do not state that figure: ACICLOVIR Viatris (catalogue row 5773) gives
children over 3 months a body-surface-area dose of 250 to 500 mg/m2 every 8 hours, and the Zovirax
leaflets (rows 374 and 4441) give 10 mg/kg every 8 hours only for immunocompromised varicella-zoster
infection and herpes encephalitis. A contradiction loses, so both aciclovir rules are pending and its
products are dark until he decides which basis to use.

## Source order for every rule (his order, recorded 2026-12-08)

1. Egyptian catalogue leaflets (package_details).
2. His Google Drive folder "نشرات" (folder id 19nVt2W6Vw_rkTU_GcXqefBsNaWNTnnrF, subfolders "نشرات TXT" and "نشرات PDF", files named EDA-<number>-<product>-VERIFIED.txt).
3. External sources: the UK emc SmPC and the DailyMed label.

A rule built on step 3 stays live and prints, and its card names it as a non-Egyptian source. Only a
contradiction from an Egyptian leaflet (step 1 or 2) takes a number down.

23. **Amoxicillin and amoxicillin_clavulanate are left untouched this pass, on purpose.** Amoxicillin's
rules 190 to 192 print 20 to 45 mg/kg a day, 30 mg/kg a day under 3 months, and 750 to 1750 mg a day in
adults. The Egyptian leaflets do not state those ranges: Biomox (catalogue row 17) and Moxacil (row 128)
give 20 to 200 mg/kg a day in 2 to 4 divided doses, and Moxipen (row 372) gives 20 to 90 mg/kg a day. For
amoxicillin_clavulanate, rules 193 and 194 are supported by Hibiotic N (row 44) and Augmentin (row 512),
but rule 195, the infant under 12 weeks at 30 mg/kg a day, has no Egyptian statement at all. Because the
gate is ingredient-wide, re-sourcing 193 and 194 alone would strand 195 and darken the whole ingredient,
so the pass was skipped and this is recorded instead.

24. **Known gate defect, to fix after the expansion, with 0003.** The two-document requirement applies to
the whole ingredient rather than to the rule that changed, so a rule whose clinical text did not change
still has to prove two documents before the ingredient can be approved again. That is why an ingredient
is only safe to re-source in a single pass in which every one of its rules can end with two independent
documents. It should be fixed at the gate, not worked around with a manufactured second source.

25. **Left untouched this pass, with the exact gap.** These were checked and skipped because at least one
rule in the ingredient cannot end with two independent documents, and a partial re-source would darken
the whole ingredient:
- Cephalexin 202 and 203 are stated by Ceporex (catalogue row 508) and Rivalexin (row 807), but 228, the
  50 to 100 mg/kg severe-infection range, is not stated verbatim by any Egyptian leaflet; Keflex (row
  262) and Gramocef (row 3566) give a normal 25 to 60 mg/kg raised to 100 mg/kg, which is not the same
  statement.
- Clarithromycin 206, the paediatric 15 mg/kg a day course, is absent from the Egyptian leaflets: Klacid
  (row 461) covers adults and adolescents only.
- Metronidazole 207, amoebiasis at 35 to 50 mg/kg a day, is absent: Flagyl (row 477) gives 30 to 40 and
  Amrizole (row 39) gives 20 to 30.

- Cotrimoxazole 208 (8 mg/kg a day of trimethoprim with 40 mg/kg a day of sulfamethoxazole, in two
  doses, for urinary tract infection or otitis media) stays on the FDA label alone. The Egyptian leaflets
  state a lower general paediatric dose and do not state this one: Sutrim Forte (row 396) and Epitrim
  (row 1042) give "about 6 mg trimethoprim and 30 mg sulfamethoxazole per kg body weight per day, given
  in two equally divided doses", and Septrin paediatric suspension (row 1308) gives the same 6 mg figure.
  The 20 mg/kg trimethoprim line in the same leaflets is the two-week high dose for Pneumocystis
  pneumonia, not this indication. Two Egyptian trade names would be needed and neither states 8 mg/kg a
  day, so the rule keeps its single document and the ingredient was left untouched this pass.
