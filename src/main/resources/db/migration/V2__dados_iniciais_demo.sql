INSERT INTO paroquias (id, nome, cidade, diocese, plano, limite_frentes, gateway_pagamento, chave_pix)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'Paróquia Nossa Senhora do Rosário', 'Pompeia/SP', 'Diocese de Marília', 'PAROQUIA_COMPLETA', NULL, 'ASAAS', 'secretaria@paroquiarosario.org.br'),
    ('22222222-2222-2222-2222-222222222222', 'Paróquia São Bento', 'Marília/SP', 'Diocese de Marília', 'FRENTE_UNICA', 1, 'MERCADO_PAGO', NULL);

INSERT INTO modalidades_paroquia (paroquia_id, codigo, label, requisito_codigo, descricao)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'MIRIM', 'Acampamento Mirim', NULL, 'Entrada livre (crianças/pré-adolescentes)'),
    ('11111111-1111-1111-1111-111111111111', 'FAC', 'FAC (Formação de Adolescentes Cristãos)', NULL, 'Entrada livre para adolescentes'),
    ('11111111-1111-1111-1111-111111111111', 'JOAM', 'JOAM (Jovens Adolescentes em Missão)', 'FAC', 'Exige ter concluído FAC'),
    ('11111111-1111-1111-1111-111111111111', 'JUVENIL', 'Acampamento Juvenil', 'JOAM', 'Exige ter concluído JOAM'),
    ('11111111-1111-1111-1111-111111111111', 'SENIOR', 'Acampamento Sênior', 'JUVENIL', 'Exige ter concluído Juvenil'),
    ('11111111-1111-1111-1111-111111111111', 'ACAMPA_CASAIS', 'Acampamento de Casais', 'ACAMPA_CASAIS', 'Exige ter concluído Acampamento de Casais'),
    ('22222222-2222-2222-2222-222222222222', 'FAC', 'FAC (Formação de Adolescentes Cristãos)', NULL, 'Entrada livre para adolescentes');

INSERT INTO usuarios_direcao (paroquia_id, modalidade_codigo, nome, email, senha_hash)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'FAC', 'Direção FAC Pompeia', 'acampamentofac@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('11111111-1111-1111-1111-111111111111', 'JOAM', 'Direção JOAM Pompeia', 'acampamentojoam@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy'),
    ('22222222-2222-2222-2222-222222222222', 'FAC', 'Direção FAC São Bento', 'fac.saobento@gmail.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy');

INSERT INTO edicoes (id, paroquia_id, modalidade_codigo, nome, local_evento, data_inicio, data_fim, taxa_campista, taxa_equipe, limite_faltas, status, datas_formacoes)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '11111111-1111-1111-1111-111111111111', 'FAC', '12º Acampamento FAC', 'Terra Nova - Pompeia/SP', '2026-10-15', '2026-10-18', 250.00, 150.00, 2, 'INSCRICOES_ABERTAS', '["1ª Formação", "2ª Formação (25/07/2026)", "3ª Formação (05/09/2026)", "Vivência (26/09/2026)"]'::jsonb),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '11111111-1111-1111-1111-111111111111', 'JOAM', '8º Acampamento JOAM', 'Terra Nova - Pompeia/SP', '2026-11-19', '2026-11-22', 280.00, 160.00, 2, 'INSCRICOES_ABERTAS', '["1ª Formação", "2ª Formação", "Vivência"]'::jsonb),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', '22222222-2222-2222-2222-222222222222', 'FAC', '4º Acampamento FAC - São Bento', 'Chácara São José - Marília/SP', '2026-09-24', '2026-09-27', 260.00, 150.00, 2, 'INSCRICOES_ABERTAS', '["1ª Formação", "2ª Formação", "Vivência"]'::jsonb);