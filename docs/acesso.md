# Acesso ao PSI

O portal local abre em http://localhost:3000 após `docker compose up -d --build`. O frontend usa a porta 3000 e as APIs usam 8085 e 8082.

## Primeira instalação

Configure o banco e uma chave JWT aleatória no arquivo local `.env`, conforme `.env.example`. Para inicializar o administrador em um banco sem esse perfil, crie `.env.admin` na raiz antes de iniciar os serviços. Use um e-mail exclusivo e uma senha aleatória de 16 a 64 caracteres ASCII sem espaços. Exemplo para Linux com OpenSSL, sem sobrescrever um arquivo existente:

```sh
(umask 077; set -C; printf 'ADMIN_EMAIL=admin@psi.local\nADMIN_PASSWORD=%s\n' "$(openssl rand -hex 24)" > .env.admin)
```

O serviço de autenticação usa esses dados uma única vez. Alterar o arquivo depois não muda a senha do usuário. Guarde as credenciais em um gerenciador de senhas. O arquivo local pode ser retirado após a inicialização. Não o envie ao Git.

## Perfis

* O administrador consulta todas as solicitações e o dashboard da empresa. Em Minhas solicitações, pode criar pedidos e alterar ou excluir os próprios pedidos abertos. Na aba Solicitantes, pode editar nome, e-mail e CPF ou excluir uma conta. A exclusão bloqueia novas requisições da conta e preserva o histórico com o nome registrado na abertura.
* Em Novo usuário, o administrador gera uma senha de 20 caracteres e cria solicitantes ou operadores. O CPF é obrigatório para essas novas contas. Copie a senha antes de sair da confirmação e entregue-a ao titular por um canal seguro.
* O solicitante acompanha os próprios pedidos e pode editar ou excluir pedidos abertos.
* O operador atende as solicitações, consulta as concluídas e acompanha os indicadores.

## Atualização de uma instalação antiga

Antes de cadastrar novos usuários, com o PostgreSQL em execução e as APIs paradas, execute uma única vez `sh docs/vincular-solicitacoes.sh` na raiz para os bancos padrão. O script preenche apenas IDs ausentes quando há exatamente uma conta com o nome original. Pedidos sem titular inequívoco ficam disponíveis para conferência pelo operador. As contas antigas continuam válidas sem CPF.

## Notificações pelo Gmail

Copie o bloco de notificações de `.env.example` para `.env`. Informe em `GMAIL_EMAIL` o endereço do remetente e em `GMAIL_APP_PASSWORD` a [senha de app do Google](https://myaccount.google.com/apppasswords) sem espaços. A conta precisa de [verificação em duas etapas](https://support.google.com/accounts/answer/185833?hl=pt-BR). Em `PORTAL_URL`, informe o endereço que os destinatários conseguem abrir. O endereço local padrão só serve para testes no próprio computador.

Após mudar as variáveis, execute `docker compose up -d --force-recreate --no-deps auth-service`. Só o serviço de autenticação usa as credenciais do Gmail. O envio usa SMTP com STARTTLS obrigatório na porta 587.

* A criação de conta pelo administrador envia o login e a senha gerada. A senha fica visível na caixa de entrada. Confira o endereço antes de salvar.
* Uma resposta nova ou alterada do operador gera um aviso com o número do pedido, sem o texto da resposta. O endereço é consultado pelo ID do titular no momento do envio. Mudar apenas o status não envia aviso.
* Sem credenciais ou em caso de falha, o sistema mantém o cadastro ou a resposta e informa o resultado na tela. Não há reenvio automático. Guarde a senha de acesso antes de sair da confirmação se precisar entregá-la manualmente.

## Verificação em duas etapas

Após validar o e-mail e a senha, o portal envia um código de seis dígitos. A primeira resposta da API é HTTP 202 e não contém token de sessão. O código vale por 10 minutos e pode ser usado uma vez. É possível pedir outro após 60 segundos. O reenvio substitui o código anterior e mantém o contador de erros. Após cinco erros, aguarde a expiração do desafio e entre novamente.

O login inicial `admin@psi.local` recebe os códigos no endereço configurado em `ADMIN_OTP_EMAIL` no arquivo `.env.admin`. Os outros usuários recebem os códigos no e-mail cadastrado. O serviço de autenticação requer a configuração de envio do Gmail. Se o envio falhar, o acesso sem dispositivo confiável fica bloqueado.

A opção **Confiar neste dispositivo por 15 dias** é individual para o navegador. O servidor valida a senha em cada login e dispensa o código durante o prazo original. Sair encerra a sessão e mantém a confiança. Para pedir o código antes do fim desse prazo, apague o cookie `psi_dispositivo` do portal. Evite marcar essa opção em computadores compartilhados.
