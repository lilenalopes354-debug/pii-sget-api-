# SGET API

API REST do Sistema de Gestão de Escalas de Trabalho (SGET).

## Tecnologias

- Java 17
- Spring Boot 4.1.1
- Spring Web MVC
- Spring Data JPA e Hibernate
- PostgreSQL
- Jakarta Bean Validation
- Maven Wrapper

O projeto não configura autenticação ou autorização. Não envie dados sensíveis para os endpoints.

## Estrutura

- `controller/`: endpoints REST para colaboradores, equipes e escalas.
- `model/`: entidades JPA `Colaborador`, `Equipe` e `Escala`.
- `repository/`: persistência com Spring Data JPA.
- `dto/`: dados de entrada para criação e atualização de escalas.
- `config/CorsConfig.java`: CORS para a interface Vite local (`http://localhost:5173`).
- `src/test/`: testes de inicialização e integração dos endpoints.

## Executar localmente

Requisitos: JDK 17 e PostgreSQL. A configuração existente em `src/main/resources/application.properties` espera uma base local chamada `sget`, acessível em `localhost:5432`. Configure credenciais válidas localmente; nunca publique senhas.

No PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

A aplicação fica disponível em `http://localhost:8080`. O teste de integração usa o PostgreSQL configurado para a aplicação; execute-o com a base acessível. Os dados criados pelos testes são revertidos ao final de cada teste.

## Validação executada

No ambiente de desenvolvimento, `.\mvnw.cmd test` concluiu com sucesso: **5 testes, 0 falhas, 0 erros e 0 ignorados**, incluindo os fluxos MockMvc abaixo. Os resultados detalhados ficam em `target/surefire-reports/` após executar o comando.

- `GET /api/health` retorna `200` e `status: ok`.
- Fluxo de colaborador: criar, listar, buscar, atualizar e excluir; a busca posterior à exclusão retorna `404`.
- Fluxo de escala: criar, listar, buscar, filtrar por período/equipe/colaborador, atualizar e excluir; a busca posterior à exclusão retorna `404`.
- Horário de escala inválido retorna `400`.

Os testes de integração executam contra o PostgreSQL configurado e revertem os dados de teste ao final de cada cenário.

## Endpoints implementados

Todos os recursos usam JSON, exceto os parâmetros de consulta.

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
