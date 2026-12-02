CREATE TRIGGER trg_reservations_no_overlap_update
BEFORE UPDATE OF room_id, check_in, check_out, status ON reservations
FOR EACH ROW
WHEN NEW.status = 'CONFIRMED'
    AND EXISTS (
        SELECT 1
        FROM reservations existing
        WHERE existing.room_id = NEW.room_id
          AND existing.status = 'CONFIRMED'
          AND existing.id <> NEW.id
          AND existing.check_in < NEW.check_out
          AND NEW.check_in < existing.check_out
    )
BEGIN
    SELECT RAISE(ABORT, 'room_unavailable: overlapping confirmed reservation');
END;
