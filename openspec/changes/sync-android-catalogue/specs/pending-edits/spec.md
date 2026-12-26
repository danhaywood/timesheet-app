## MODIFIED Requirements

### Requirement: Pending feedback and simulated delivery
Android SHALL show an accessible count across dates separately from local save status without implying connectivity.
Only a matching complete acknowledgement SHALL count as delivery in the corresponding real or simulated exchange.
Android SHALL count a logical edit once until every part is acknowledged or explicitly resolved and keep unresolved edits pending across restart.
Android SHALL isolate simulated receipts and preserve legacy uncertain work without treating it as authorised for dispatch.

#### Scenario: Retry and resolve
- **WHEN** a boundary and a deletion survive restart and the first acknowledgement arrives twice
- **THEN** one edit remains through a simulated conflict until its replacement is dispatched and acknowledged

#### Scenario: Deliver part of a mixed edit

- **WHEN** a single save creates a ticket and assigns it to a booking and the ticket command succeeds
- **THEN** its accepted generation and revision survive restart and the booking remains pending under the original logical edit
- **AND** repeat catalogue sync neither resends the ticket nor sends or acknowledges the booking
- **AND** independent catalogue work can proceed past the pending booking

#### Scenario: Separate exceptions from pending work

- **WHEN** BA-M-ESTUIX is absent without a deletion marker and there are no queued edits
- **THEN** the result shows one unresolved project and the Local pending count remains zero
