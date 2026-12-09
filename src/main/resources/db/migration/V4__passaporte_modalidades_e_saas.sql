-- 1. Adiciona a coluna jsonb na tabela pessoas
ALTER TABLE pessoas
    ADD COLUMN IF NOT EXISTS modalidades_concluidas jsonb DEFAULT '[]'::jsonb;

-- 2. Migra os dados antigos (modalidade_nivel_maximo e concluiu_casais) para a nova lista
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'pessoas' AND column_name = 'modalidade_nivel_maximo'
    ) THEN
        UPDATE pessoas
        SET modalidades_concluidas = jsonb_build_array(UPPER(TRIM(modalidade_nivel_maximo)))
        WHERE modalidade_nivel_maximo IS NOT NULL
          AND TRIM(modalidade_nivel_maximo) <> ''
          AND (modalidades_concluidas IS NULL OR modalidades_concluidas = '[]'::jsonb);
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'pessoas' AND column_name = 'concluiu_casais'
    ) THEN
        UPDATE pessoas
        SET modalidades_concluidas = modalidades_concluidas || '["ACAMPA_CASAIS"]'::jsonb
        WHERE concluiu_casais = TRUE
          AND NOT (modalidades_concluidas @> '["ACAMPA_CASAIS"]'::jsonb);
    END IF;
END $$;

-- 3. Remove as colunas legadas da tabela pessoas
ALTER TABLE pessoas
    DROP COLUMN IF EXISTS modalidade_nivel_maximo,
    DROP COLUMN IF EXISTS concluiu_casais;

-- 4. Garante as colunas do Trial de 5 dias e Assinatura SaaS na tabela paroquias
ALTER TABLE paroquias
    ADD COLUMN IF NOT EXISTS status_assinatura VARCHAR(30) DEFAULT 'TRIAL',
    ADD COLUMN IF NOT EXISTS ciclo_cobranca VARCHAR(20) DEFAULT 'ANUAL',
    ADD COLUMN IF NOT EXISTS trial_inicio_em TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS trial_expira_em TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS assinatura_valida_ate TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS saas_customer_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS saas_subscription_id VARCHAR(100),
    ADD COLUMN IF NOT EXISTS gateway VARCHAR(40) DEFAULT 'PIX_MANUAL',
    ADD COLUMN IF NOT EXISTS chave_pix VARCHAR(120),
    ADD COLUMN IF NOT EXISTS api_token VARCHAR(255);

UPDATE paroquias
SET trial_inicio_em = NOW(),
    trial_expira_em = NOW() + INTERVAL '5 days',
    status_assinatura = 'TRIAL'
WHERE trial_expira_em IS NULL
  AND (status_assinatura IS NULL OR status_assinatura = 'TRIAL');