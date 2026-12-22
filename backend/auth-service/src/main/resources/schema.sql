-- Atualiza a restrição das instalações anteriores. Em um banco vazio o Hibernate cria a tabela.
ALTER TABLE IF EXISTS tb_usuarios DROP CONSTRAINT IF EXISTS tb_usuarios_role_check,
    ADD CONSTRAINT tb_usuarios_role_check CHECK (role IN ('ROLE_SOLICITANTE','ROLE_OPERADOR','ROLE_ADMIN'));

CREATE TABLE IF NOT EXISTS login_desafios (
    usuario_id bigint PRIMARY KEY REFERENCES tb_usuarios(id) ON DELETE CASCADE,
    desafio uuid NOT NULL UNIQUE,
    destino text NOT NULL,
    codigo_hash text NOT NULL,
    enviado timestamp with time zone NOT NULL DEFAULT now(),
    expira timestamp with time zone NOT NULL,
    erros int NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS login_dispositivos (
    token_hash text PRIMARY KEY,
    usuario_id bigint NOT NULL REFERENCES tb_usuarios(id) ON DELETE CASCADE,
    destino text NOT NULL,
    expira timestamp with time zone NOT NULL
);
