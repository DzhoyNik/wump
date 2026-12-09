-- The legacy database already has its own access policy. Seed only new databases.
INSERT INTO app_users (login, password_salt, password_hash)
SELECT demo.login, demo.password_salt, demo.password_hash
FROM (VALUES
    ('alice', X'4eaef83c91b4991d19035c6ddcc6173b', X'd71f8bcc53c726caabef1308e37f0a47a2f027af3074bd05beb5f021c36d0520'),
    ('bob', X'44b4318fdb917c3b2604187a6b4e352e', X'f01f21d12634a1505556c8a7c721c73e9feb82329033feb24586a79c5d2c5cfd')
) AS demo(login, password_salt, password_hash)
WHERE NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'APP_USERS'
);

INSERT INTO resources (resource_path, volume_limit)
SELECT demo.resource_path, demo.volume_limit
FROM (VALUES
    ('A', 100),
    ('A.B', 50),
    ('A.B.C', 20),
    ('A.B.C.f_d', 5),
    ('A.A8B', 30),
    ('A.A8B.C', 15),
    ('A.A8B.C.f_d', 5),
    ('Tools', 10),
    ('Tools.Run', 10)
) AS demo(resource_path, volume_limit)
WHERE NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'APP_USERS'
);

UPDATE resources AS child
SET parent_id = (
    SELECT parent.id FROM resources AS parent
    WHERE parent.resource_path = REGEXP_REPLACE(child.resource_path, '[.][^.]+$', '')
)
WHERE child.resource_path LIKE '%.%'
AND NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'APP_USERS'
);

INSERT INTO resource_grants (user_id, resource_id, action_name)
SELECT account.id, resource.id, demo.action_name
FROM (VALUES
    ('alice', 'A', 'READ'),
    ('alice', 'A.B', 'WRITE'),
    ('alice', 'A.B.C', 'EXECUTE'),
    ('bob', 'A.A8B', 'READ'),
    ('bob', 'Tools', 'EXECUTE')
) AS demo(login, resource_path, action_name)
JOIN app_users AS account ON account.login = demo.login
JOIN resources AS resource ON resource.resource_path = demo.resource_path
WHERE NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_NAME = 'APP_USERS'
);
