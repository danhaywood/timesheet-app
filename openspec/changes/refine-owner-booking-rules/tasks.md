## 1. Owner rules and exact durations

- [ ] 1.1 Add configurable whole-minute booking alongside decimal owner increments and cover owner creation and starter data for Dan, Seb and Andi.
- [ ] 1.2 Store and validate exact activity durations and ticket amounts, testing Seb's half-hour rule and Dan's existing quarter-hour checks.
- [ ] 1.3 Apply exact interval arithmetic to placement, corrections and shared boundaries, testing adjacency, overlap, midnight and atomic rejection.

## 2. Totals and persistence

- [ ] 2.1 Aggregate exact durations for day, project and client totals and test rounding with Andi's four entries on 28 April.
- [ ] 2.2 Verify persistence of exact times and ticket amounts, repeated Seb rows, deferred DSP checks and working-day version protection across reloads.

## 3. Administration

- [ ] 3.1 Expose owner rules and minute-accurate entry and correction in Wicket while retaining decimal duration entry for Dan and Seb.
- [ ] 3.2 Test authenticated administration for all three examples, including editing Andi's notes without changing the interval.
- [ ] 3.3 Update the backend README with the three booking rules, examples and rounding behaviour.
