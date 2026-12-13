# Harness lessons: how this repo's CI proves things

Engineering lessons about this repository's build and test machinery. Data rules for the catalogue
and the dose tables do not live here - they live with the catalogue work, because a rule about the
data would be found by the wrong reader in an app repo. If a lesson is about how the app is built,
proved or shipped, it belongs in this file.

Every entry below cost a wrong claim first. The point of writing them down is that the next person
tries a different shape instead of a fourth retry.

## A green job proves only what it executed

- The emulator action ran each line of a `script:` block in its own `sh -c`, so `status=0` set on one
  line was empty on the next and `exit: Illegal number:` meant every job exit code that day was
  meaningless. Any green from that period is a green about nothing. The fix is one script file, run
  with `bash`, and a count read from the JUnit XML rather than from an exit code.
- Read the executed count, not the tick. `tests executed: N across M result files` is the number; a
  class that wrote no XML, or wrote XML with `tests="0"`, is a failure even though the job is green.
- A build cache or a shallow clone can produce a green that skipped the work. The executed count is
  the proof of execution; the tick is not.

## A number carried from the previous shape of a thing is a claim, not a measurement

- A shot fixture typed a concentration of 91.4 that no server ever sent; the view returned 80. Every
  frame built on it was evidence about a number no phone shows. Fixtures now take server values from a
  recorded object with the query in its doc comment, and a test asserts the two agree.
- A run was reported as "four frames rendered" after the class had been cut to two tests and produced
  two frames. The frames were right and the count was stale, which is the same failure one size down.

## Check the surface the app reads, not the function that returns the field

- A safety stop in one function was taken as proof that the app withheld a value, when the app read a
  different object entirely and got the value from a component-level column. Reading the view the app
  selects from, and what its CASE expression does, settled in one query what two agents had argued
  about for an hour.

## A credential you do not have and a route you do not have are different statements

- "No working credential for that project" was true and "no route" was not: the project reference was
  in the worktree and the credential was already in the vault. Only the connection between the two was
  missing. Before reporting a blocker, say which of the two it is.

## One class per job is not sufficient on its own

Stall durations, measured today on the same commit, all against a three-minute baseline for the runs
that did complete:

| shape | result |
| --- | --- |
| two proof classes in one job | 24 min, cancelled |
| two classes in one job, re-dispatched | 26 min, cancelled |
| two single-class jobs dispatched at once | 26 min each, cancelled |
| one single-class job, nothing else running | 10 min 26 s, cancelled |

So the shape is not the whole story and neither is concurrency. Design the next attempt with the
durations in front of you, and do not spend a fourth configuration on the same day.

## A test hook that fires after the code it intercepts is not a test

- The interactions search had an `InteractionsSearchErrorForTest` hook that was checked after the
  search call, so in a test with no network the effect threw before reaching it and the error state
  the test asserted on was never drawn. The red looked like a user-facing bug in the screen and was
  entirely the hook's position. Check a forcing hook before the thing it replaces, and only when a
  test sets it.
- The same suite run caught a shot test asserting the old behaviour of a rule that had been changed
  deliberately: it built the dose lookup by hand instead of the one the app builds from the server
  row. A fixture that constructs its own input proves the fixture; make it model the row the app
  actually reads.

## A red that names a defect is not the same as a red that names a timeout

- Two reds in one evening, same gate, opposite value. The first named two tests and two causes and
  cost fourteen minutes; it caught a shot test asserting behaviour that had deliberately changed and
  a test hook that fired after the code it was meant to intercept. Worth every minute, and it earned
  a rebuild on the fixed tree.
- The second named nothing: eleven cases of one shot class timing out at 60 seconds each with
  AppNotIdleException, in a class that had passed every case in 14 seconds twenty minutes earlier on
  the parent commit, in a run whose throughput was 30 per cent lower. That is the machine, not the
  app, and a rebuild is only justified because the cheap experiment - run the same tree again - is
  what separates intermittent from causal. If the same cases time out twice, the class joins the
  exclusion the other animation-settling classes already have, and the release report says what was
  switched off and what proof it was not.
