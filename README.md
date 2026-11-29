# SGET API

API REST do Sistema de Gestão de Escalas de Trabalho (SGET).

## Tecnologias

- Java 17
- Spring Boot 4.1.1
- Spring Web MVC
- Spring Data JPA e Hibernate
- PostgreSQL
- Jakarta Bean Validation
- Spring Security com sessão HTTP, cookies e proteção CSRF
- BCrypt para armazenamento de senhas
- SMTP configurável para recuperação de senha
- Maven Wrapper

Os endpoints de negócio exigem autenticação. A gestão de contas exige perfil `ADMIN`; o endpoint de saúde e os fluxos públicos de login/recuperação são exceções. Não envie segredos para o repositório.

## Estrutura

- `controller/`: endpoints REST para colaboradores, equipes e escalas.
- `model/`: entidades JPA de negócio, usuários, perfis e tokens de recuperação.
- `repository/`: persistência com Spring Data JPA.
- `dto/`: contratos de entrada e saída da API.
- `service/`: gestão de usuários e recuperação de senha.
- `config/SecurityConfig.java`: autenticação por sessão, CSRF e autorização por perfil.
- `config/CorsConfig.java`: CORS com credenciais para origens autorizadas.
- `config/AdminBootstrap.java`: criação inicial opcional de administrador via variáveis de ambiente.
- `src/test/`: testes de inicialização e integração dos endpoints.

## Executar localmente

Requisitos: JDK 17 e PostgreSQL. A configuração existente em `src/main/resources/application.properties` espera uma base local chamada `sget`, acessível em `localhost:5432`. Configure credenciais válidas localmente; nunca publique senhas.

No PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

A aplicação fica disponível em `http://localhost:8080`. Configure `SGET_ADMIN_EMAIL` e `SGET_ADMIN_PASSWORD` antes da primeira execução para criar a conta administrativa inicial; a senha deve ter entre 12 e 72 caracteres. Sem as duas variáveis, a API inicia, mas registra um aviso e não cria uma conta padrão.

Para produção, também configure:

| Variável | Finalidade | Exemplo de configuração |
|---|---|---|
| `APP_CORS_ALLOWED_ORIGINS` | Origens adicionais da UI, separadas por vírgula | `https://sua-ui.example` |
| `APP_UI_BASE_URL` | Base da UI usada no link de redefinição | `https://sua-ui.example` |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` | Envio de e-mails de recuperação | Valores fornecidos pelo serviço SMTP |
| `SESSION_COOKIE_SAME_SITE`, `CSRF_COOKIE_SAME_SITE` | Política SameSite dos cookies | `None` para UI e API em sites diferentes |
| `SESSION_COOKIE_SECURE`, `CSRF_COOKIE_SECURE` | Restringe cookies a HTTPS | `true` em produção HTTPS |
| `PORT` | Porta HTTP fornecida pelo Render | É detectada automaticamente pela API; padrão local `8080` |

Quando a UI e a API estiverem em domínios diferentes, configure ambos os cookies com `SameSite=None` e `Secure=true`, CORS com a origem exata da UI e HTTPS nos dois serviços. A recuperação de senha responde `503` quando SMTP não está configurado; em implantação, valide o envio real de e-mail.

As origens `http://localhost:5173` e `https://sget-ui.vercel.app` estão incluídas na lista permitida padrão. `APP_CORS_ALLOWED_ORIGINS` permite acrescentar outros domínios exatos. Reinicie/reimplante o serviço da API depois de alterar variáveis no Render.

Como `*.vercel.app` e `*.onrender.com` são domínios diferentes, navegadores com bloqueio de cookies de terceiros podem impedir a sessão entre UI e API. Para uma sessão confiável, configure domínios próprios sob o mesmo domínio registrável (por exemplo, `app.exemplo.com` e `api.exemplo.com`) e mantenha HTTPS.

O teste de integração usa o PostgreSQL configurado para a aplicação; execute-o com a base acessível. Os dados criados pelos testes são revertidos ao final de cada teste.

## Validação executada

No ambiente de desenvolvimento, `.\mvnw.cmd test` concluiu com sucesso: **15 testes, 0 falhas, 0 erros e 0 ignorados**, incluindo os fluxos MockMvc abaixo. Os resultados detalhados ficam em `target/surefire-reports/` após executar o comando.

- `GET /api/health` retorna `200` e `status: ok`.
- Fluxo de colaborador: criar, listar, buscar, atualizar e excluir; a busca posterior à exclusão retorna `404`.
- Fluxo de escala: criar, listar, buscar, filtrar por período/equipe/colaborador, atualizar e excluir; a busca posterior à exclusão retorna `404`.
- Horário de escala inválido retorna `400`.
- Login cria sessão, permite consultar `/api/auth/me`, rejeita senha incorreta e retorna `401` sem sessão.
- Endpoint CSRF emite token no cookie legível pela SPA; logout invalida a sessão.
- Perfil `USUARIO` não acessa gestão de contas (`403`); uma conta não pode desativar a si própria.
- Preflight CORS aceita `https://sget-ui.vercel.app` com credenciais e rejeita origem desconhecida.

Os testes de integração executam contra o PostgreSQL configurado e revertem os dados de teste ao final de cada cenário.

## Endpoints implementados

Todos os recursos usam JSON, exceto os parâmetros de consulta.

| Método | Endpoint | Acesso | Descrição |
|---|---|---|---|
| `GET` | `/api/auth/csrf` | Público | Emite token CSRF para uso nos próximos envios. |
| `POST` | `/api/auth/login` | Público + CSRF | Autentica e cria sessão. |
| `GET` | `/api/auth/me` | Autenticado | Retorna a conta da sessão atual. |
| `POST` | `/api/auth/logout` | Autenticado + CSRF | Encerra a sessão. |
| `POST` | `/api/auth/password-reset-requests` | Público + CSRF | Solicita e-mail com token temporário de redefinição. |
| `POST` | `/api/auth/password-resets` | Público + CSRF | Redefine a senha com token válido. |
| `GET` | `/api/usuarios` | `ADMIN` | Lista contas sem retornar hashes de senha. |
| `POST` | `/api/usuarios` | `ADMIN` + CSRF | Cria conta; perfil padrão `USUARIO`. |
| `PATCH` | `/api/usuarios/{id}/perfil?perfil=ADMIN` | `ADMIN` + CSRF | Altera perfil, sem permitir autoalteração ou remover o último administrador ativo. |
| `PUT` | `/api/usuarios/{id}/status?ativo=false` | `ADMIN` + CSRF | Ativa/desativa conta, sem permitir autoalteração ou desativar o último administrador ativo. |

Os endpoints de dados de negócio descritos abaixo exigem sessão autenticada. Operações `DELETE` também exigem perfil `ADMIN`. Toda requisição de alteração deve enviar o token CSRF no cabeçalho `X-XSRF-TOKEN`; a UI cuida desse fluxo automaticamente.

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/health` | Verifica se a API responde. |
| `GET` | `/api/equipes` | Lista equipes. |
| `POST` | `/api/colaboradores` | Cria colaborador (`201`). |
| `GET` | `/api/colaboradores` | Lista colaboradores. |
| `GET` | `/api/colaboradores/{id}` | Busca colaborador; `404` quando ausente. |
| `PUT` | `/api/colaboradores/{id}` | Atualiza colaborador. |
| `DELETE` | `/api/colaboradores/{id}` | Exclui colaborador (`204`). |
| `POST` | `/api/escalas` | Cria escala (`201`), com validação de horário, recorrência, equipe e colaboradores. |
| `GET` | `/api/escalas` | Lista escalas. |
| `GET` | `/api/escalas/{id}` | Busca escala; `404` quando ausente. |
| `PUT` | `/api/escalas/{id}` | Atualiza escala e valida seus dados. |
| `DELETE` | `/api/escalas/{id}` | Exclui escala (`204`). |
| `GET` | `/api/escalas/periodo?inicio=AAAA-MM-DD&fim=AAAA-MM-DD` | Filtra escalas por intervalo de datas. |
| `GET` | `/api/escalas/equipe/{equipeId}` | Filtra escalas por equipe. |
| `GET` | `/api/escalas/colaborador/{colaboradorId}` | Filtra escalas por colaborador. |

### Exemplo de verificação

Com a aplicação em execução:

```powershell
Invoke-RestMethod http://localhost:8080/api/health
```

Resposta esperada:

```json
{
  "status": "ok",
  "message": "API SGET funcionando"
}
```

### Exemplo de criação de escala

```http
POST http://localhost:8080/api/escalas
Content-Type: application/json
```

```json
{
  "nome": "Plantão da manhã",
  "data": "2026-11-30",
  "horaInicio": "08:00:00",
  "horaFim": "12:00:00",
  "observacoes": "Cobertura da equipe",
  "equipeId": 1,
  "colaboradorIds": [],
  "tipoRecorrencia": "PONTUAL",
  "dataFimRecorrencia": null
}
```

Os IDs enviados devem existir. Os tipos de recorrência aceitos são `PONTUAL`, `DIARIA`, `SEMANAL` e `MENSAL`; uma recorrência não pontual exige uma data final.

## Entrega 4 — autenticação e gestão

| Tarefa implementada | Status | Commit | Evidência |
|---|---|---|---|
| Login por e-mail e senha, com sessão HTTP | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `POST /api/auth/login`; cobertura em `AuthIntegrationTests`. |
| Logout e consulta do usuário autenticado | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `POST /api/auth/logout` e `GET /api/auth/me`. |
| Proteção dos recursos de negócio e autorização por perfil | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `SecurityConfig`; sessão obrigatória e gestão administrativa restrita. |
| Cadastro de contas apenas por administradores | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `POST /api/usuarios`, senha protegida com BCrypt. |
| Listagem e alteração de perfil/status | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `GET/PATCH/PUT /api/usuarios`; impede autoalteração e perda do último administrador. |
| Recuperação de senha com token aleatório, temporário, de uso único e armazenado com hash | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `POST /api/auth/password-reset-requests` e `POST /api/auth/password-resets`. |
| Envio de redefinição por e-mail configurável | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `RecuperacaoSenhaService`; SMTP via variáveis de ambiente. |
| Proteção CSRF, sessão e CORS configuráveis para SPA | Implementada | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | `SecurityConfig`, `CorsConfig` e testes de acesso. |
| Documentar configuração de deploy da API com variáveis externas | Instruções concluídas; deploy pendente | [`174d706`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/174d706) | Instruções abaixo; não há implantação executada nem credenciais armazenadas no repositório. |

As ações recomendadas no encontro não foram descritas nas informações recebidas e não foram presumidas. A tabela registra apenas os itens implementados a partir dos cartões e do escopo confirmado.

### Publicar a API no Render com Docker

O erro `failed to read dockerfile: open Dockerfile: no such file or directory` ocorre porque o serviço Render está configurado para usar Docker e o repositório não tinha um arquivo `Dockerfile` na raiz. O repositório agora inclui `Dockerfile` e `.dockerignore`.

No serviço Web já criado no Render, confira:

1. **Runtime:** Docker.
2. **Branch:** `main`.
3. **Root Directory:** vazio (raiz do repositório).
4. **Dockerfile Path:** `./Dockerfile`.
5. **Docker Build Context Directory:** `.`.
6. Salve e execute **Manual Deploy → Deploy latest commit**.

Configure no painel do serviço (não no repositório) `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `SGET_ADMIN_EMAIL`, `SGET_ADMIN_PASSWORD`, `APP_CORS_ALLOWED_ORIGINS`, `APP_UI_BASE_URL` e as variáveis SMTP. Use a URL JDBC do PostgreSQL Render (`jdbc:postgresql://...`) e o host/credenciais apropriados. O Render fornece `PORT`; a aplicação já usa essa variável. O Dockerfile compila sem executar testes porque os testes de integração precisam de PostgreSQL acessível; rode `.\mvnw.cmd test` antes de publicar.

O código Docker e as instruções foram adicionados ao GitHub, mas o deploy do Render, o painel, banco, credenciais e SMTP devem ser configurados no serviço correspondente.

## Tarefas da API implementadas

A tabela separa as operações demonstráveis no código para facilitar a conferência do mínimo de oito tarefas. O status do Trello foi deixado de fora conforme o escopo atual. O commit de implementação indicado é o commit agregado da Entrega 3; os testes de integração adicionados posteriormente estão associados ao commit de documentação e testes.

| Tarefa implementada | Projeto | Commit | Evidência no projeto |
|---|---|---|---|
| Expor endpoint de saúde da API | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`GET /api/health`](src/main/java/br/com/sget/api/HealthController.java); validado em [`healthEndpointReturnsOperationalStatus`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Listar equipes | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`GET /api/equipes`](src/main/java/br/com/sget/api/controller/EquipeController.java). |
| Criar colaborador com validação | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`POST /api/colaboradores`](src/main/java/br/com/sget/api/controller/ColaboradorController.java); fluxo integrado de CRUD em [`collaboratorCanBeCreatedListedUpdatedAndDeleted`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Listar colaboradores | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`GET /api/colaboradores`](src/main/java/br/com/sget/api/controller/ColaboradorController.java); fluxo integrado de CRUD em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Buscar colaborador por ID e responder `404` quando ausente | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`GET /api/colaboradores/{id}`](src/main/java/br/com/sget/api/controller/ColaboradorController.java); testado antes e depois da exclusão em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Atualizar colaborador | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`PUT /api/colaboradores/{id}`](src/main/java/br/com/sget/api/controller/ColaboradorController.java); fluxo de atualização em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Excluir colaborador | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`DELETE /api/colaboradores/{id}`](src/main/java/br/com/sget/api/controller/ColaboradorController.java); verifica `204` e `404` posterior em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Criar escala com validação de dados, equipe, colaboradores e horários | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`POST /api/escalas`](src/main/java/br/com/sget/api/controller/EscalaController.java); cenários válidos e horário inválido em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Listar escalas e buscar uma escala por ID | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`GET /api/escalas` e `GET /api/escalas/{id}`](src/main/java/br/com/sget/api/controller/EscalaController.java); fluxo integrado em [`scheduleCanBeCreatedFilteredUpdatedAndDeleted`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Atualizar escala existente | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`PUT /api/escalas/{id}`](src/main/java/br/com/sget/api/controller/EscalaController.java); testado em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Excluir escala e retornar `404` em busca posterior | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | [`DELETE /api/escalas/{id}`](src/main/java/br/com/sget/api/controller/EscalaController.java); testado em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |
| Filtrar escalas por período, equipe e colaborador | API | [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c) | Endpoints em [`EscalaController`](src/main/java/br/com/sget/api/controller/EscalaController.java) e consultas em [`EscalaRepository`](src/main/java/br/com/sget/api/repository/EscalaRepository.java); três filtros exercitados em [`ApiEndpointsIntegrationTests`](src/test/java/br/com/sget/api/ApiEndpointsIntegrationTests.java). |

O commit que adicionou esta matriz e os testes de integração é [`83b3793`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/83b37931f3bb83c3306efefaded9d5ecafdb6697). O resultado executado está resumido em [Validação executada](#validação-executada); o Maven também gera relatórios locais em `target/surefire-reports/`.

## Histórico da implementação

- [`8549f5b` — Entrega 3: CRUD completo da API](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c)

O histórico completo e o estado atual do projeto estão no [repositório GitHub da API](https://github.com/lilenalopes354-debug/pii-sget-api-).
