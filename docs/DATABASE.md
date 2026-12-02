# CONCURRENCY — Preventing Double Bookings

## 1. The race condition

Suppose Maya and Omar request R7 for November 12–14 at almost the same time.

Unsafe flow:
1. Maya checks availability and sees free.
2. Omar checks availability and sees free.
3. Maya inserts a reservation.
4. Omar inserts a reservation.
5. Two confirmed reservations overlap.

This is a check-then-act race condition.

## 2. Correctness rule

Availability search is informational. The authoritative conflict check must happen as part of the same protected operation that inserts the reservation.

## 3. SQLite strategy

SQLite permits only one active writer at a time. Use an immediate write transaction so the write lock is acquired before checking availability.

Transaction algorithm:
1. Open a connection configured with foreign keys and busy timeout.
2. Begin an immediate transaction.
3. Query for a confirmed overlapping reservation for the selected room.
4. If found, roll back and return unavailable.
5. Otherwise insert the reservation.
6. Commit.
7. On any exception, roll back and propagate a mapped failure.
8. Close resources.

Overlap SQL condition:
```sql
existing.check_in < :requested_check_out
AND :requested_check_in < existing.check_out
```
Filter to the same `room_id` and `status = 'CONFIRMED'`.

Use prepared statements for all parameters.

## 4. JDBC transaction implementation warning

SQLite `BEGIN IMMEDIATE` must be used consistently with the JDBC driver's transaction behavior. Do not call `setAutoCommit(false)` and then blindly execute `BEGIN IMMEDIATE` if the driver has already opened a deferred transaction.

Choose one implementation strategy, verify it with the exact Xerial driver version, and test it. Explicit SQL transaction control while JDBC auto-commit remains enabled is one possible strategy:
- execute `BEGIN IMMEDIATE`;
- execute prepared query and insert;
- execute `COMMIT`;
- on failure execute `ROLLBACK`.

Use careful `try/finally` handling so a failed operation cannot leave a transaction open on a reused connection.

## 5. Busy handling

Configure a bounded busy timeout. If the database remains locked:
- do a small bounded retry only for recognized SQLite busy/locked errors;
- use backoff;
- do not retry validation failures, unavailable conflicts or arbitrary SQL errors;
- show a friendly “database is busy; try again” message if retry is exhausted.

## 6. Defense in depth

Consider a SQLite trigger that rejects an inserted or updated CONFIRMED reservation when an overlapping CONFIRMED reservation exists for the same room. This protects against future code paths that accidentally bypass the service. The immediate transaction is still required for a clear serialized workflow.

## 7. Cancellation concurrency

Cancellation must update status transactionally. Once the cancellation commits, subsequent availability checks should ignore that reservation. If cancellation and booking happen simultaneously, SQLite write serialization determines the committed order; each operation must re-check the state it relies on.

## 8. Required tests

Use two separate connections and concurrent worker threads against the same temporary database file:
- both attempt same room and same dates;
- both attempt overlapping but non-identical ranges;
- two adjacent ranges are both accepted;
- a cancelled booking no longer blocks;
- busy/locked behavior is mapped safely.

Assert that the final database contains no pair of overlapping CONFIRMED reservations for the same room. Do not test only mocked repository calls.
