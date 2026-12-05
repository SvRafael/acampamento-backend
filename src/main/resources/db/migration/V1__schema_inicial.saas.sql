CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. PARÓQUIAS (Tenants SaaS + Plano + Conta de Recebimento Própria)
CREATE TABLE paroquias (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome VARCHAR(160) NOT NULL,
    cidade VARCHAR(100) NOT NULL,
    diocese VARCHAR(120),
    plano VARCHAR(30) NOT NULL DEFAULT 'PAROQUIA_COMPLETA', -- FRENTE_UNICA | PAROQUIA_COMPLETA | REDE_FORANIA
    limite_frentes INT,                                      -- 1 para FRENTE_UNICA, NULL para ilimitado
    gateway_pagamento VARCHAR(30) DEFAULT 'ASAAS',
    chave_pix VARCHAR(160),
    gateway_api_token VARCHAR(255),
    repassar_taxa_cartao BOOLEAN NOT NULL DEFAULT TRUE,
    max_parcelas_cartao INT NOT NULL DEFAULT 6,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. FRENTES / MODALIDADES DA PARÓQUIA (Cadeia por pré-requisito)
CREATE TABLE modalidades_paroquia (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    codigo VARCHAR(50) NOT NULL,
    label VARCHAR(120) NOT NULL,
    requisito_codigo VARCHAR(50),
    descricao VARCHAR(255),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_modalidade_paroquia UNIQUE (paroquia_id, codigo)
);

-- 3. USUÁRIOS DA DIREÇÃO (Isolados por Paróquia + Frente)
CREATE TABLE usuarios_direcao (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    modalidade_codigo VARCHAR(50) NOT NULL,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_usuario_modalidade FOREIGN KEY (paroquia_id, modalidade_codigo)
        REFERENCES modalidades_paroquia(paroquia_id, codigo)
);

-- 4. EQUIPES DE TRABALHO PERSONALIZÁVEIS POR PARÓQUIA + FRENTE
CREATE TABLE equipes_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    modalidade_codigo VARCHAR(50) NOT NULL,
    codigo VARCHAR(60) NOT NULL,
    nome VARCHAR(100) NOT NULL,
    icone VARCHAR(60) NOT NULL DEFAULT 'mdi-account-group',
    ordem INT NOT NULL DEFAULT 1,
    CONSTRAINT uq_equipe_frente UNIQUE (paroquia_id, modalidade_codigo, codigo)
);

-- 5. EDIÇÕES DE ACAMPAMENTO
CREATE TABLE edicoes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    modalidade_codigo VARCHAR(50) NOT NULL,
    nome VARCHAR(140) NOT NULL,
    local_evento VARCHAR(180),
    data_inicio DATE,
    data_fim DATE,
    taxa_campista NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    taxa_equipe NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    limite_faltas INT NOT NULL DEFAULT 2,
    status VARCHAR(30) NOT NULL DEFAULT 'INSCRICOES_ABERTAS', -- PLANEJAMENTO | INSCRICOES_ABERTAS | EM_ANDAMENTO | ENCERRADO
    datas_formacoes JSONB NOT NULL DEFAULT '[]'::jsonb,
    encerrado_em TIMESTAMPTZ,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. PASSAPORTE ÚNICO POR CPF (Cadastro Mestre Global da Pessoa)
CREATE TABLE pessoas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cpf VARCHAR(11) NOT NULL UNIQUE,
    nome_completo VARCHAR(160) NOT NULL,
    sexo VARCHAR(1) NOT NULL,
    data_nascimento DATE,
    whatsapp VARCHAR(20),
    tamanho_camiseta VARCHAR(10),
    instagram VARCHAR(80),
    profissao VARCHAR(100),
    tipo_sanguineo VARCHAR(5),
    alergias TEXT,
    sacramentos JSONB NOT NULL DEFAULT '[]'::jsonb,
    cursos_santo_andre JSONB NOT NULL DEFAULT '[]'::jsonb,
    modalidade_nivel_maximo VARCHAR(50),
    concluiu_casais BOOLEAN NOT NULL DEFAULT FALSE,
    historico_equipes_legado JSONB NOT NULL DEFAULT '[]'::jsonb,
    talentos TEXT,
    token_atualizacao VARCHAR(80) UNIQUE,
    uso_imagem_aceito BOOLEAN NOT NULL DEFAULT FALSE,
    lgpd_aceito BOOLEAN NOT NULL DEFAULT TRUE,
    data_aceite_termos TIMESTAMPTZ,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. VÍNCULO HÍBRIDO PASSAPORTE <-> PARÓQUIA
CREATE TABLE pessoa_paroquia (
    pessoa_id UUID NOT NULL REFERENCES pessoas(id) ON DELETE CASCADE,
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    vinculado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (pessoa_id, paroquia_id)
);

-- 8. INSCRIÇÕES NA EQUIPE DE TRABALHO POR EDIÇÃO
CREATE TABLE inscricoes_equipe (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    edicao_id UUID NOT NULL REFERENCES edicoes(id) ON DELETE CASCADE,
    pessoa_id UUID NOT NULL REFERENCES pessoas(id) ON DELETE RESTRICT,
    equipe_alocada VARCHAR(60),
    funcao VARCHAR(20) NOT NULL DEFAULT 'SERVO', -- SERVO | COORDENADOR
    servindo_outro_acampamento BOOLEAN NOT NULL DEFAULT FALSE,
    qual_outro_acampamento VARCHAR(140),
    indisponibilidade_datas JSONB NOT NULL DEFAULT '[]'::jsonb,
    presencas JSONB NOT NULL DEFAULT '{}'::jsonb,
    valor_pago NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_servo_edicao UNIQUE (edicao_id, pessoa_id)
);

-- 9. CAMPISTAS INSCRITOS POR EDIÇÃO
CREATE TABLE campistas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    edicao_id UUID NOT NULL REFERENCES edicoes(id) ON DELETE CASCADE,
    numero_inscricao INT NOT NULL,
    nome_completo VARCHAR(160) NOT NULL,
    cpf VARCHAR(11),
    data_nascimento DATE,
    sexo VARCHAR(1) NOT NULL,
    celular_campista VARCHAR(20),
    rede_social VARCHAR(80),
    nome_pai VARCHAR(160),
    nome_mae VARCHAR(160),
    responsavel_nome VARCHAR(160) NOT NULL,
    responsavel_rg VARCHAR(30) NOT NULL,
    telefone_responsavel VARCHAR(20) NOT NULL,
    escola VARCHAR(140),
    sacramentos JSONB NOT NULL DEFAULT '[]'::jsonb,
    fez_mirim BOOLEAN NOT NULL DEFAULT FALSE,
    tamanho_camiseta VARCHAR(10),
    familiar_trabalhando VARCHAR(160),
    possui_alerta_medico BOOLEAN NOT NULL DEFAULT FALSE,
    descricao_medica TEXT,
    medicamentos_continuos JSONB NOT NULL DEFAULT '[]'::jsonb,
    uso_imagem_aceito BOOLEAN NOT NULL DEFAULT FALSE,
    autorizacao_lgpd_aceita BOOLEAN NOT NULL DEFAULT TRUE,
    data_aceite_termos TIMESTAMPTZ,
    valor_pago NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_numero_campista_edicao UNIQUE (edicao_id, numero_inscricao)
);

-- 10. LIVRO CAIXA DA EDIÇÃO
CREATE TABLE movimentacoes_financeiras (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    edicao_id UUID NOT NULL REFERENCES edicoes(id) ON DELETE CASCADE,
    data_movimentacao DATE NOT NULL,
    tipo VARCHAR(15) NOT NULL, -- ENTRADA | SAIDA
    categoria VARCHAR(100) NOT NULL,
    descricao VARCHAR(255) NOT NULL,
    forma_pagamento VARCHAR(50) NOT NULL,
    valor NUMERIC(10, 2) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. TRANSAÇÕES ONLINE & WEBHOOKS
CREATE TABLE pagamentos_online (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    edicao_id UUID NOT NULL REFERENCES edicoes(id) ON DELETE CASCADE,
    tipo_inscricao VARCHAR(20) NOT NULL, -- EQUIPE | CAMPISTA
    registro_id UUID NOT NULL,
    gateway VARCHAR(30) NOT NULL,
    gateway_tx_id VARCHAR(120) NOT NULL UNIQUE,
    protocolo_nsu VARCHAR(60) NOT NULL,
    forma_pagamento VARCHAR(40) NOT NULL, -- PIX | CARTAO_CREDITO
    parcelas INT NOT NULL DEFAULT 1,
    valor_liquido_paroquia NUMERIC(10, 2) NOT NULL,
    valor_cobrado_pagador NUMERIC(10, 2) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'AGUARDANDO', -- AGUARDANDO | CONFIRMADO | CANCELADO | ESTORNADO
    confirmado_em TIMESTAMPTZ,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_edicoes_paroquia_mod ON edicoes(paroquia_id, modalidade_codigo);
CREATE INDEX idx_campistas_paroquia ON campistas(paroquia_id);
CREATE INDEX idx_campistas_cpf ON campistas(cpf);
CREATE INDEX idx_inscricoes_edicao ON inscricoes_equipe(edicao_id);
CREATE INDEX idx_pagamentos_registro ON pagamentos_online(tipo_inscricao, registro_id);