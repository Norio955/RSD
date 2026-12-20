UPDATE public.cli_test
SET description = 'SHOULD BE ROLLED BACK'
WHERE id = 1;

DO $$
BEGIN
    IF current_database() = 'db_8' THEN
        RAISE EXCEPTION 'Intentional rollback test failure';
END IF;
END
$$;