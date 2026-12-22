#!/bin/sh
# Execute uma vez, antes de cadastrar novos usuários em uma instalação antiga.
set -eu
docker compose exec -T postgres sh -eu -c '
  users=$(psql -Xq -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d auth_db -c "COPY (SELECT min(id), nome FROM tb_usuarios GROUP BY nome HAVING count(*)=1) TO STDOUT")
  {
    echo "BEGIN; CREATE TEMP TABLE titulares (id bigint, nome text); COPY titulares FROM STDIN;"
    if [ -n "$users" ]; then printf "%s\n" "$users"; fi
    printf "%s\n" "\."
    echo "UPDATE tb_solicitacoes s SET solicitante_id = t.id FROM titulares t WHERE s.solicitante_id IS NULL AND s.solicitante_nome = t.nome;
          SELECT count(*) AS sem_titular FROM tb_solicitacoes WHERE solicitante_id IS NULL; COMMIT;"
  } | psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d solicitacao_db
'
