CREATE TABLE IF NOT EXISTS public.cli_test (
                                               id integer PRIMARY KEY,
                                               description varchar(100) NOT NULL
    );

INSERT INTO public.cli_test (id, description)
VALUES (1, 'CLI successful execution')
    ON CONFLICT (id) DO UPDATE
                            SET description = EXCLUDED.description;