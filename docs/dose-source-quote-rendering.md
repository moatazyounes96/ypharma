# Where a dose rule's source text can appear

Recorded Dec 8, 2026, so the source_quote work does not reopen the question.

## The admin platform cannot render or misquote a dose rule

There is no repository for the admin platform. It is PHP on the cPanel host at
`pharmadex.kineticegypt.com/admin/`, with the source archived as a zip on Drive; it is not part of this
repo (the `server/` folder here holds only the ratings endpoints).

Its pages are: users (read-only), professional-account verification, the catalog and the
drug/leaflet editor with audit log, notifications, community moderation, ratings, moderator
permissions. None of them knows what a dose rule is.

The dose rules live in the separate clinical project and reach the app only through
`db/migrations/dose-*.sql`. So the only place a rule's `source_quote` is ever rendered is the app's
own dose card (`ui/screens2/DoseScreen.kt`, the `rule.sourceQuote` block at the end of `RuleCard`),
which wraps the text in quotation marks in the composable rather than in the data.

Consequence for that work: the quote marks are one expression in `DoseScreen.kt`. No other surface
has to change, and no admin-side edit can put words in a leaflet's mouth.

## Why the card carries no quotation marks (2026-12-08, approved by Moataz)

The card shows the label's own text as an excerpt under the source line and does not wrap it in
quotation marks. The reason is durable rather than typographic: the card cannot guarantee that a
future rule's `source_quote` is contiguous verbatim text, and a pair of quotation marks asserts
exactly that. A paraphrase inside quotes tells a pharmacist the label said words it did not, and
one writer adding a rule later can break the claim without touching the card. Without the marks,
the block reads as the excerpt it is.

The 86 paraphrased quotes still get replaced with the label's own sentences in the data; that work
stands on its own, because a paraphrase is worse evidence than the sentence whether or not it is
quoted.

## Sample frames

`app/src/test/java/com/younes/pharmadex/SourceExcerptShotTest.kt` renders the real card from a
`source_quote` supplied in the test, through `ClinicalReference.parseRule`, with no network and no
database. Strings come from `app/src/test/resources/source-quotes.txt`, one block per string,
separated by a line of dashes; line breaks inside a block are kept, so a table-shaped excerpt
renders as it really would. One frame per string, from the shipping path: there is no switch on the
quotation marks any more, and the frames are what the app renders.
