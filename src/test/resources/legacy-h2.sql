CREATE TABLE IF NOT EXISTS app_users (
    login VARCHAR PRIMARY KEY,
    password_salt VARBINARY(16) NOT NULL CHECK (OCTET_LENGTH(password_salt) = 16),
    password_hash VARBINARY(32) NOT NULL CHECK (OCTET_LENGTH(password_hash) = 32)
);

CREATE TABLE IF NOT EXISTS resources (
    resource_path VARCHAR PRIMARY KEY,
    parent_path VARCHAR REFERENCES resources(resource_path),
    volume_limit INTEGER NOT NULL CHECK (volume_limit >= 0),
    CHECK (parent_path IS NOT DISTINCT FROM NULLIF(REGEXP_REPLACE(resource_path, '[.][^.]+$', ''), resource_path))
);

CREATE TABLE IF NOT EXISTS resource_grants (
    login VARCHAR NOT NULL REFERENCES app_users(login),
    resource_path VARCHAR NOT NULL REFERENCES resources(resource_path),
    action_name VARCHAR(7) NOT NULL CHECK (action_name IN ('read', 'write', 'execute')),
    PRIMARY KEY (login, resource_path, action_name)
);

SET AUTOCOMMIT FALSE;

INSERT INTO app_users (login, password_salt, password_hash)
SELECT seed.login, seed.password_salt, seed.password_hash
FROM (VALUES
    ('alice', X'4eaef83c91b4991d19035c6ddcc6173b', X'd71f8bcc53c726caabef1308e37f0a47a2f027af3074bd05beb5f021c36d0520'),
    ('bob', X'44b4318fdb917c3b2604187a6b4e352e', X'f01f21d12634a1505556c8a7c721c73e9feb82329033feb24586a79c5d2c5cfd')
) AS seed(login, password_salt, password_hash)
WHERE NOT EXISTS (SELECT 1 FROM app_users WHERE login = seed.login);

INSERT INTO resources (resource_path, parent_path, volume_limit)
SELECT seed.resource_path, seed.parent_path, seed.volume_limit
FROM (VALUES
    ('A', NULL, 100),
    ('Tools', NULL, 10)
) AS seed(resource_path, parent_path, volume_limit)
WHERE NOT EXISTS (SELECT 1 FROM resources WHERE resource_path = seed.resource_path);

INSERT INTO resources (resource_path, parent_path, volume_limit)
SELECT seed.resource_path, seed.parent_path, seed.volume_limit
FROM (VALUES
    ('A.B', 'A', 50),
    ('A.A8B', 'A', 30),
    ('Tools.Run', 'Tools', 10)
) AS seed(resource_path, parent_path, volume_limit)
WHERE NOT EXISTS (SELECT 1 FROM resources WHERE resource_path = seed.resource_path);

INSERT INTO resources (resource_path, parent_path, volume_limit)
SELECT seed.resource_path, seed.parent_path, seed.volume_limit
FROM (VALUES
    ('A.B.C', 'A.B', 20),
    ('A.A8B.C', 'A.A8B', 15)
) AS seed(resource_path, parent_path, volume_limit)
WHERE NOT EXISTS (SELECT 1 FROM resources WHERE resource_path = seed.resource_path);

INSERT INTO resources (resource_path, parent_path, volume_limit)
SELECT seed.resource_path, seed.parent_path, seed.volume_limit
FROM (VALUES
    ('A.B.C.f_d', 'A.B.C', 5),
    ('A.A8B.C.f_d', 'A.A8B.C', 5)
) AS seed(resource_path, parent_path, volume_limit)
WHERE NOT EXISTS (SELECT 1 FROM resources WHERE resource_path = seed.resource_path);

INSERT INTO resource_grants (login, resource_path, action_name)
SELECT seed.login, seed.resource_path, seed.action_name
FROM (VALUES
    ('alice', 'A', 'read'),
    ('alice', 'A.B', 'write'),
    ('alice', 'A.B.C', 'execute'),
    ('bob', 'A.A8B', 'read'),
    ('bob', 'Tools', 'execute')
) AS seed(login, resource_path, action_name)
WHERE NOT EXISTS (
    SELECT 1 FROM resource_grants
    WHERE login = seed.login AND resource_path = seed.resource_path AND action_name = seed.action_name
);

COMMIT;
