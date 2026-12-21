## MODIFIED Requirements

### Requirement: Navigate invoicing periods and clients
Previous Period and Next Period SHALL open the adjacent existing period for the same client in chronological order.
Change Period SHALL offer only that client's periods.
Previous Client and Next Client SHALL follow client names in case-insensitive alphabetical order, skipping clients without periods.
Change Client SHALL offer only clients with periods.
Client navigation SHALL open the period covering the original start date or the nearest date range, preferring the earlier period for equal distances.
Existing periods SHALL take priority even across gaps.
If no earlier period exists for the client and the current period starts on the first of a month, Previous Period SHALL create and open the entire preceding calendar month.
If no later period exists for the client and the current period ends on the last day of a month, Next Period SHALL create and open the entire following calendar month.
The new period SHALL use the same client and a label consisting of the English month name and year.
Directions without an existing destination or an eligible month SHALL be disabled.
Only invoking an eligible action without an existing destination SHALL create a period.
All other navigation SHALL leave stored data unchanged.

#### Scenario: Move between split and monthly periods
- **WHEN** an operator opens DSP Part 1 and selects Next Period
- **THEN** DSP Part 2 opens
- **WHEN** the operator switches to ECP with a single December period
- **THEN** ECP December opens
- **AND** switching back to DSP opens Part 1 because the ECP period starts on 1 December

#### Scenario: Skip gaps and empty clients
- **WHEN** a client with no periods sorts between two clients with periods
- **THEN** Next Client skips the empty client
- **AND** if the starting date is equally distant from two destination periods the earlier period opens

#### Scenario: Extend the only month for a client
- **WHEN** the only period is December 2026 and the operator selects Previous Period
- **THEN** November 2026 opens covering 1–30 November for the same client
- **WHEN** the operator returns to December and selects Next Period
- **THEN** January 2027 opens covering 1–31 January for that client
- **AND** revisiting either month reuses the existing period

#### Scenario: Respect partial boundaries
- **WHEN** the only period runs from 2 to 20 April
- **THEN** Previous Period and Next Period are disabled
