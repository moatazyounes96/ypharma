# Where a dose rule's source text can appear

Recorded Dec 8, 2026, so the source_quote work does not reopen the question.

## The admin platform cannot render or misquote a dose rule

There is no repository for the admin platform. It is PHP on the cPanel host at
`ypharma.kineticegypt.com/admin/`, with the source archived as a zip on Drive; it is not part of this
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

## Sample frames

`app/src/test/java/com/younes/ypharma/SourceExcerptShotTest.kt` renders the real card from a
`source_quote` supplied in the test, through `ClinicalReference.parseRule`, with no network and no
database. Strings come from `app/src/test/resources/source-quotes.txt`, one block per string,
separated by a line of dashes; line breaks inside a block are kept, so a table-shaped excerpt
renders as it really would. `DoseExcerptQuoted` (test scaffolding in `DoseScreen.kt`, always true in
the app) switches the quotation marks, so both variants come from one code path.
