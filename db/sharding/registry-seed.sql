INSERT INTO public.shard_mapping (shard_key, jdbc_url)
VALUES
    ('db_0', 'jdbc:postgresql://127.0.0.1:5540/db_0'),
    ('db_1', 'jdbc:postgresql://127.0.0.1:5540/db_1'),
    ('db_2', 'jdbc:postgresql://127.0.0.1:5540/db_2'),
    ('db_3', 'jdbc:postgresql://127.0.0.1:5540/db_3'),
    ('db_4', 'jdbc:postgresql://127.0.0.1:5541/db_4'),
    ('db_5', 'jdbc:postgresql://127.0.0.1:5541/db_5'),
    ('db_6', 'jdbc:postgresql://127.0.0.1:5541/db_6'),
    ('db_7', 'jdbc:postgresql://127.0.0.1:5541/db_7'),
    ('db_8', 'jdbc:postgresql://127.0.0.1:5542/db_8'),
    ('db_9', 'jdbc:postgresql://127.0.0.1:5542/db_9'),
    ('db_a', 'jdbc:postgresql://127.0.0.1:5542/db_a'),
    ('db_b', 'jdbc:postgresql://127.0.0.1:5542/db_b'),
    ('db_c', 'jdbc:postgresql://127.0.0.1:5543/db_c'),
    ('db_d', 'jdbc:postgresql://127.0.0.1:5543/db_d'),
    ('db_e', 'jdbc:postgresql://127.0.0.1:5543/db_e'),
    ('db_f', 'jdbc:postgresql://127.0.0.1:5543/db_f')
    ON CONFLICT (shard_key) DO UPDATE
                                   SET jdbc_url = EXCLUDED.jdbc_url,
                                   version = CASE
                                   WHEN shard_mapping.jdbc_url IS DISTINCT FROM EXCLUDED.jdbc_url
                                   THEN shard_mapping.version + 1
                                   ELSE shard_mapping.version
END;