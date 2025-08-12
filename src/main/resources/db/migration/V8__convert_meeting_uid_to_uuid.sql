-- Ensure all existing values in 'uid' are valid UUIDs
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM meeting WHERE uid !~ '^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$'
  ) THEN
    RAISE EXCEPTION 'Some meeting.uid values are not valid UUIDs. Fix them before running this migration.';
  END IF;
END
$$;

-- Alter the column type using a cast
ALTER TABLE meeting
  ALTER COLUMN uid TYPE uuid USING uid::uuid;
