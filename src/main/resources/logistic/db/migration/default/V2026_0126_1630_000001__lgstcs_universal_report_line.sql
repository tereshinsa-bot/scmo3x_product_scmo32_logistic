DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = 'public'
          AND table_name = 'lgstcs_universal_report_line'
    ) THEN

    ALTER TABLE lgstcs_universal_report_line
    ALTER COLUMN description TYPE VARCHAR(4000),
    ALTER COLUMN customerorderDesc TYPE VARCHAR(4000),
    ALTER COLUMN note TYPE VARCHAR(4000);

    END IF;
END
$$;