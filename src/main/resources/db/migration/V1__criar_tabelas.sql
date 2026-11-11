CREATE TABLE clientes (
    id_cliente  INTEGER GENERATED ALWAYS AS IDENTITY,
    nome        VARCHAR(100) NOT NULL,
    cpf_cnpj    VARCHAR(18)  NOT NULL,
    telefone    VARCHAR(20)  NOT NULL,
    email       VARCHAR(120),
    endereco    VARCHAR(255) NOT NULL,

    CONSTRAINT pk_cliente          PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_cpf_cnpj UNIQUE (cpf_cnpj)
);

CREATE TABLE equipamentos (
    id_equipamento  INTEGER GENERATED ALWAYS AS IDENTITY,
    tipo            VARCHAR(50) NOT NULL,
    marca           VARCHAR(50) NOT NULL,
    modelo          VARCHAR(80) NOT NULL,
    numero_serie    VARCHAR(80) NOT NULL,
    data_entrada    DATE,
    id_cliente      INTEGER NOT NULL,

    CONSTRAINT pk_equipamento PRIMARY KEY (id_equipamento),
    CONSTRAINT fk_equipamento_cliente
        FOREIGN KEY (id_cliente) REFERENCES clientes (id_cliente)
            ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT uq_equipamento_numero_serie UNIQUE (numero_serie),
    CONSTRAINT uq_equipamento_cliente UNIQUE (id_equipamento, id_cliente)
);

CREATE TABLE tecnicos (
    id_tecnico       INTEGER GENERATED ALWAYS AS IDENTITY,
    nome             VARCHAR(100) NOT NULL,
    cpf              VARCHAR(14)  NOT NULL,
    telefone         VARCHAR(20)  NOT NULL,
    especialidade    VARCHAR(50)  NOT NULL,
    data_contratacao DATE NOT NULL,

    CONSTRAINT pk_tecnico     PRIMARY KEY (id_tecnico),
    CONSTRAINT uq_tecnico_cpf UNIQUE (cpf)
);

CREATE TABLE ordens_servico (
    id_ordem            INTEGER GENERATED ALWAYS AS IDENTITY,
    data_abertura       DATE NOT NULL DEFAULT CURRENT_DATE,
    data_conclusao      DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'ABERTA',
    descricao_problema  TEXT NOT NULL,
    valor_total         NUMERIC(10,2) NOT NULL DEFAULT 0,
    id_cliente          INTEGER NOT NULL,
    id_equipamento      INTEGER NOT NULL,
    id_tecnico          INTEGER,

    CONSTRAINT pk_ordem_servico PRIMARY KEY (id_ordem),
    CONSTRAINT ck_ordem_status  CHECK (status IN
        ('ABERTA', 'EM_ANDAMENTO', 'AGUARDANDO_PECA', 'CONCLUIDA', 'CANCELADA')),
    CONSTRAINT ck_ordem_valor   CHECK (valor_total >= 0),
    CONSTRAINT ck_ordem_datas   CHECK (data_conclusao IS NULL
                                    OR data_conclusao >= data_abertura),
    CONSTRAINT ck_ordem_tecnico CHECK (status IN ('ABERTA', 'CANCELADA')
                                    OR id_tecnico IS NOT NULL),
    CONSTRAINT fk_ordem_cliente
        FOREIGN KEY (id_cliente) REFERENCES clientes (id_cliente)
            ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_ordem_equipamento_cliente
        FOREIGN KEY (id_equipamento, id_cliente)
            REFERENCES equipamentos (id_equipamento, id_cliente)
            ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_ordem_tecnico
        FOREIGN KEY (id_tecnico) REFERENCES tecnicos (id_tecnico)
            ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE servicos_realizados (
    id_servico     INTEGER GENERATED ALWAYS AS IDENTITY,
    descricao      VARCHAR(255) NOT NULL,
    valor          NUMERIC(10,2) NOT NULL,
    data_execucao  DATE NOT NULL DEFAULT CURRENT_DATE,
    id_ordem       INTEGER NOT NULL,

    CONSTRAINT pk_servico_realizado PRIMARY KEY (id_servico),
    CONSTRAINT ck_servico_valor     CHECK (valor >= 0),
    CONSTRAINT fk_servico_ordem
        FOREIGN KEY (id_ordem) REFERENCES ordens_servico (id_ordem)
            ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE historicos_status (
    id_historico  INTEGER GENERATED ALWAYS AS IDENTITY,
    status        VARCHAR(20) NOT NULL,
    data_hora     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_ordem      INTEGER NOT NULL,

    CONSTRAINT pk_historico_status PRIMARY KEY (id_historico),
    CONSTRAINT ck_historico_status CHECK (status IN
                                          ('ABERTA', 'EM_ANDAMENTO', 'AGUARDANDO_PECA', 'CONCLUIDA', 'CANCELADA')),
    CONSTRAINT fk_historico_ordem
        FOREIGN KEY (id_ordem) REFERENCES ordens_servico (id_ordem)
            ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE usuarios (
    id_usuario     INTEGER GENERATED ALWAYS AS IDENTITY,
    nome           VARCHAR(100) NOT NULL,
    email          VARCHAR(120) NOT NULL,
    senha_hash     VARCHAR(100) NOT NULL,
    perfil         VARCHAR(10)  NOT NULL DEFAULT 'CLIENTE',
    id_cliente     INTEGER,
    id_tecnico     INTEGER,
    data_cadastro  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
    CONSTRAINT uq_usuario_email   UNIQUE (email),
    CONSTRAINT uq_usuario_cliente UNIQUE (id_cliente),
    CONSTRAINT uq_usuario_tecnico UNIQUE (id_tecnico),
    CONSTRAINT ck_usuario_perfil  CHECK (perfil IN ('CLIENTE', 'TECNICO', 'ADMIN')),
    CONSTRAINT ck_usuario_vinculo CHECK (
        (perfil = 'CLIENTE' AND id_cliente IS NOT NULL AND id_tecnico IS NULL) OR
        (perfil = 'TECNICO' AND id_tecnico IS NOT NULL AND id_cliente IS NULL) OR
        (perfil = 'ADMIN'   AND id_cliente IS NULL AND id_tecnico IS NULL)),
    CONSTRAINT fk_usuario_cliente FOREIGN KEY (id_cliente)
        REFERENCES clientes (id_cliente) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_usuario_tecnico FOREIGN KEY (id_tecnico)
        REFERENCES tecnicos (id_tecnico) ON UPDATE CASCADE ON DELETE RESTRICT
);