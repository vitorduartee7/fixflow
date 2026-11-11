CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO usuarios (nome, email, senha_hash, perfil)
VALUES ('Admin',
        'admin@fixflow.com',
        crypt('admin123', gen_salt('bf', 10)),
        'ADMIN');