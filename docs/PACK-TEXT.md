# Pack text

The words a screen shows come from the pack, not from the app. Two rules keep them readable.

## Semicolons

Pack text must not carry a space in front of a semicolon. `impairment ; and severe renal
impairment` is wrong; `impairment; and severe renal impairment` is right.

The app normalises this when it builds the contraindication line (`DosePlanner.contraindicationLine`),
but that is a safety net, not a licence to ship dirty text: the same strings go out in exports and
appear in every other place the source text is shown. The next pack build must clean the stored
`source_note`, `source_dose_text` and `source_freq_text` with the same rule, so the data is right at
the source and the render-side normalisation has nothing left to fix.

Seen on the device in 1.0.188 (26 Dec 2026) on loxoprofen PD-DOSE-12713, which read
`ممنوع: Contraindicated in severe hepatic impairment ; and severe renal impairment`.
