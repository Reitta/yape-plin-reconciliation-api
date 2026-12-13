CREATE TABLE webhook_operation_locks (
    bucket INTEGER PRIMARY KEY
);

INSERT INTO webhook_operation_locks (bucket)
SELECT high.n * 16 + low.n
FROM (VALUES (0), (1), (2), (3), (4), (5), (6), (7), (8), (9), (10), (11), (12), (13), (14), (15)) AS high(n)
CROSS JOIN (VALUES (0), (1), (2), (3), (4), (5), (6), (7), (8), (9), (10), (11), (12), (13), (14), (15)) AS low(n);
