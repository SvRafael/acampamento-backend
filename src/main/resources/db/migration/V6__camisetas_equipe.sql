-- 1. Valores das camisetas na configuração da edição
ALTER TABLE edicoes
    ADD COLUMN IF NOT EXISTS valor_camiseta_tema NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS valor_camiseta_servir NUMERIC(10, 2) NOT NULL DEFAULT 0.00;

-- 2. Escolha das camisetas e valor total calculado na inscrição da equipe
ALTER TABLE inscricoes_equipe
    ADD COLUMN IF NOT EXISTS tamanho_camiseta_tema VARCHAR(30) NOT NULL DEFAULT 'NAO_COMPRAR',
    ADD COLUMN IF NOT EXISTS tamanho_camiseta_servir VARCHAR(30) NOT NULL DEFAULT 'NAO_COMPRAR',
    ADD COLUMN IF NOT EXISTS valor_total_devido NUMERIC(10, 2);

-- Preenche valor_total_devido nos registros já existentes com a taxa_equipe da edição
UPDATE inscricoes_equipe ie
SET valor_total_devido = COALESCE(e.taxa_equipe, 0.00)
FROM edicoes e
WHERE ie.edicao_id = e.id
  AND ie.valor_total_devido IS NULL;