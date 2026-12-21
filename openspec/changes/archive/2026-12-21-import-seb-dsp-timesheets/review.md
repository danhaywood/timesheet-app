# Review of import-seb-dsp-timesheets

Compared the proposal tip `cc1fba8` with `14e5ebe`, including implementation commits `f43ee3f` and `c9a735e`.
Local scope at `14e5ebe` included the follow-up edits to SebSheet and SebSheetTest, the task checklist and the manual pack through MT-8.
The private workbook was excluded.

## Regressions introduced by this change

No open findings.

### Resolved P1 — Reject embedded delimiters before inferring the column count

`backend/webapp/src/main/java/com/danhaywood/timesheetapp/SebSheet.java:32–41` at `14e5ebe` splits on every tab and infers the width from that split.
Before this change there was no clipboard importer.
With the new importer, a headerless four-column Excel row containing a quoted WI Description with two embedded tabs can silently change the booked duration.
For example, paste the following line with literal tabs.

```text
07/12/2026	001	"Title	1	end"	6
```

The parser sees six cells and takes 1 as Hours, ignores the rest of the title as Days and uses 6 as the notes.
One hour passes Seb's increment check and can be confirmed in place of the original six.
The local fix at `backend/webapp/src/main/java/com/danhaywood/timesheetapp/SebSheet.java:34–38` checks quoted fields before inferring the width.
The fragment beginning with an unmatched quote now triggers a line-specific error and blocks confirmation.
The regression test at `backend/webapp-tests/src/test/java/com/danhaywood/timesheetapp/SebSheetTest.java:42–50` covers the example, embedded newlines, malformed quotes and escaped quotes.
MT-8 checks the corresponding Wicket behaviour.

## Pre-existing defects

No findings.

## Verification and open questions

Reviewed the Git diff, proposal, design, requirements, task list, manual pack, current domain rules and archived owner booking rules.
Traced the pasted input through parsing, preview, confirmation and recording against the test cases.
This was a static review.
I did not run Maven, exercise a browser or inspect private workbook contents.
