CREATE TABLE IF NOT EXISTS pessoas_paroquias (
    pessoa_id UUID NOT NULL REFERENCES pessoas(id) ON DELETE CASCADE,
    paroquia_id UUID NOT NULL REFERENCES paroquias(id) ON DELETE CASCADE,
    PRIMARY KEY (pessoa_id, paroquia_id)
);

-- Migra automaticamente os vínculos existentes caso a tabela pessoas tenha paroquia_id
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'pessoas' AND column_name = 'paroquia_id'
    ) THEN
        INSERT INTO pessoas_paroquias (pessoa_id, paroquia_id)
        SELECT id, paroquia_id
        FROM pessoas
        WHERE paroquia_id IS NOT NULL
        ON CONFLICT DO NOTHING;
    END IF;
END $$;