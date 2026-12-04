# Group screens and engine vs the node (4 Dec 2026)

Checked against the node source (`capital-oracle-projects`, `com.harvana.node`), not against docs. Method and result per layer.

| Layer | How it was checked | Result |
|---|---|---|
| XML layouts vs Java | Script: every `R.id` / `getIdentifier("…","id")` in the group classes and create wizard against every `@+id` in `res/layout*`, menus, includes | All ids exist. `btn_detail_close_month` exists in no layout; the code already falls back to a dialog. |
| Endpoints | Every `/api/v1/{circle,accum,fixed,genloan,forgive-default,group-roles,admin-recovery}` path in the app against the controllers' `@PostMapping`/`@GetMapping` | `sync.NodeGroupClient` (used by every screen): all match. `chain.NodeGroupClient`: `fixed/*-vote` (dead code) and `genloan/guardian-signature` do not exist on the node (fixed: `stage-guardian-signature`). |
| Request bodies | Field names each app method sends vs the node's `*Request` model fields | `sync` client: all match. `chain.genLoanRepay` sent `address` and no `loanId` (node reads `borrowerAddress`, `loanId`): every repay was rejected. Fixed. |
| Signed messages | Node `*Request` classes compiled here; `getCanonicalMessage()` run with generated values and compared with `GroupCanonical` and its golden tests | Every group message matches, including the coin and grace tails on create. |
| Create wizard limits | Node constants (`CIRCLE_MIN/MAX_MEMBERS`, cycle hours, `MAX_GRACE_HOURS`, `ACCUM_MAX_INTEREST_RATE_BPS`, bond formula) vs the wizard checks | Match: 3-12 members, 1-30 day rounds, grace ≤ 7 days, interest ≤ 5%/day (node allows 50%), bond = contribution × (members − 1). |
| States | State strings the node writes vs what `CircleSnapshot` / `AccumSnapshot` / `FixedSnapshot` read | Circle `WITHDRAWN` was not handled: "Withdraw bond" was offered after withdrawal, to defaulted members and before `bondReleaseEligibleTimestamp`. Fixed. |
| Loan amounts | `GenLoanEngine` interest and close rule vs the Loans tab | The node closes a loan at principal + daily interest (to the ms, until the repayment confirms); the tab asked for principal − repaid, so loans never closed and went LATE. Network loan amounts also used HARV's 8 decimals for 6-decimal stable coins (a repay moved 100×). Fixed (`engine/NodeLoanMath`, `Amounts.toRaw/human`). |

Not covered: the node's own correctness (taken as the source of truth), and anything only a device shows (layout rendering, real network replies).

`LoansFragmentLogic`, `MembersFragmentLogic`, `PaymentFragmentLogic`, `OverviewFragmentLogic`, `NoticesFragmentLogic` and `LoanDetailSheet` are not reached from any screen. The guardian button there treated the group admin as a guardian; on the node a guardian is one of the keys in `harvana.guardians.public-keys`.
