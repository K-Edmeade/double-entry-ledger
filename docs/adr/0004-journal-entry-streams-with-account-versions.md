# ADR-0004: Journal entry streams with versioned accounts

- **Status:** Accepted
- **Date:** 2026-12-03

## Context
ADR-0002 requires per-account optimistic concurrency but leaves stream granularity open. This ADR decides both.

A stream is the unit the version check protects. A journal entry always touches two or more accounts, and account-level
rules must be enforced at write time: no posting against a stale balance now, and holds and limits later (#22).

## Decision
- Streams: one stream per journal entry. A single `JournalEntryPosted` event holds all of its postings, and the stream ID
  is the journal ID.
- Accounts: an `accounts` table holding `account_id`, `balance` and `version`. Every account an entry touches is updated
  with a guarded `UPDATE ... WHERE version = ?`.
- Transaction: the event append, the account updates and the outbox row commit or roll back together. If any account
  update changes zero rows, another write got there first and the whole transaction is retried.
- Source of truth: the events. The `accounts` table is the concurrency guard and the current balance, and can be rebuilt
  by replaying the events.

## Alternatives considered
- **One stream per account:** protects each account through its own stream version, but splits every entry across
  several streams. Reversals, the outbox and reconciliation would all need to reassemble entries from pieces.
- **One stream per journal entry, no account versions:** simple and contention-free, but every entry is a new stream,
  so the version check never fires. The only protection would be the application checking a balance before writing,
  and because the check and the write are separate steps (a check-then-act race), two concurrent debits can both read
  the same balance, both pass, and overdraw the account. Fixing it needs a lock on the account row, which is the
  per-account guard this ADR adopts anyway.

## Consequences
- **Positive:** the entry stays whole as one event, and every account it touches is protected. The unique
  `(stream_id, version)` constraint also rejects the same journal ID being posted twice, which helps idempotency (#12).
- **Negative:** two consistency mechanisms to keep straight: events are the truth, the `accounts` table is the guard.
  A full account statement needs a query by account rather than a single stream read.
- **Negative:** hot accounts serialise. Protecting an account means writes to it happen one at a time; no design removes
  this without giving up the protection.
- **Revisit if:** the hot-account test in Phase 3 shows unacceptable contention. Splitting a hot account into
  sub-accounts or batching postings are the first options.
