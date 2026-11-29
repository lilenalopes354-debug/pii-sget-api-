# Entrega 3 — API SGET

Este documento complementa a entrega com evidências encontradas no repositório da API. A correspondência com cartões do Trello e o desenvolvimento da interface precisam ser confirmados nos respectivos projetos e no quadro do grupo; não são inferidos aqui.

## Repositórios e versionamento

- **API:** [pii-sget-api no GitHub](https://github.com/lilenalopes354-debug/pii-sget-api-)
- **Branch observada:** `main`
- **Commit disponível:** [`8549f5b`](https://github.com/lilenalopes354-debug/pii-sget-api-/commit/8549f5b502d5bb6e10be615ce94d2e6c092cbf9c), “Entrega 3: CRUD completo da API” (09/10/2026)
- **Histórico local observado:** um commit acessível nesta cópia. O commit agrega o estado da entrega; não há evidência neste histórico de commits separados por funcionalidade.
- **Integração remota:** a branch local `main` está associada a `origin/main`.

## Tecnologias do back-end

| Item | Tecnologia/evidência |
|---|---|
| Linguagem | Java; o projeto configura `java.version` como 17 em `pom.xml`. |
| Framework | Spring Boot 4.1.1, com Spring Web MVC. |
| Persistência/ORM | Spring Data JPA e Hibernate. |
| Banco de dados | PostgreSQL, configurado em `src/main/resources/application.properties`. |
| Validação | Jakarta Bean Validation, aplicada aos dados de entrada e às regras de escala. |
| Build e dependências | Maven, com Maven Wrapper (`mvnw` e `mvnw.cmd`). |
| Autenticação | Não foi identificada configuração de autenticação ou autorização no código inspecionado. Não afirmar que a API exige login. |

O arquivo de configuração aponta para uma instância PostgreSQL local. Antes de executar, configure uma base `sget` acessível e credenciais válidas; não publique senhas ou outros segredos no documento.

## Estrutura identificada

- `controller/`: controladores REST de equipes, colaboradores e escalas.
- `model/`: entidades JPA `Equipe`, `Colaborador` e `Escala`.
- `repository/`: repositórios Spring Data JPA.
- `dto/`: objeto de entrada para criação e atualização de escalas.
- `config/`: configuração CORS; permite a origem local `http://localhost:5173`.
- `HealthController`: endpoint simples para verificar disponibilidade.

As entidades persistidas correspondem às tabelas `equipes`, `colaboradores` e `escalas`; escalas também se relacionam com colaboradores pela tabela de associação `escala_colaboradores`.

## Endpoints observados

Todos os endpoints abaixo são relativos à raiz da API. Os dados são enviados e recebidos em JSON, salvo parâmetros de consulta.

| Método | Caminho | Comportamento |
|---|---|---|
| `GET` | `/api/health` | Retorna estado e mensagem de funcionamento. |
| `GET` | `/api/equipes` | Lista equipes. |
| `POST` | `/api/colaboradores` | Cria colaborador; resposta `201 Created`. |
| `GET` | `/api/colaboradores` | Lista colaboradores. |
| `GET` | `/api/colaboradores/{id}` | Busca colaborador; retorna `404` se não encontrado. |
| `PUT` | `/api/colaboradores/{id}` | Atualiza colaborador existente; retorna `404` se não encontrado. |
| `DELETE` | `/api/colaboradores/{id}` | Exclui colaborador; resposta `204 No Content` ou `404` se não encontrado. |
| `POST` | `/api/escalas` | Cria escala; valida horários, recorrência e referências; resposta `201 Created`. |
| `GET` | `/api/escalas` | Lista escalas. |
| `GET` | `/api/escalas/{id}` | Busca escala; retorna `404` se não encontrada. |
| `PUT` | `/api/escalas/{id}` | Atualiza escala existente e valida os dados. |
| `DELETE` | `/api/escalas/{id}` | Exclui escala; resposta `204 No Content` ou `404` se não encontrada. |
| `GET` | `/api/escalas/periodo?inicio={data}&fim={data}` | Filtra escalas entre datas. |
| `GET` | `/api/escalas/equipe/{equipeId}` | Filtra escalas por equipe. |
| `GET` | `/api/escalas/colaborador/{colaboradorId}` | Filtra escalas por colaborador. |

Nas escalas, o fim deve ser posterior ao início. Os tipos de recorrência aceitos são `PONTUAL`, `DIARIA`, `SEMANAL` e `MENSAL`; recorrências não pontuais exigem data final igual ou posterior à data da escala.

### Exemplo de criação de escala

```http
POST /api/escalas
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
  "colaboradorIds": [1],
  "tipoRecorrencia": "PONTUAL",
  "dataFimRecorrencia": null
}
```

Os IDs de equipe e colaboradores precisam existir no banco. O exemplo documenta o formato esperado; não é evidência de uma chamada executada.

## Inventário de funcionalidades da API

Os itens abaixo são uma decomposição documental do que está presente no código, para facilitar a conferência com o Trello. **Não são IDs nem títulos confirmados de cartões.** A coluna do Trello fica pendente de validação pelo grupo. O commit indicado é o commit agregado disponível, não uma atribuição individual de autoria por tarefa.

| Tarefa/funcionalidade observada | Projeto | Status no Trello | Commit disponível | Evidência no código |
|---|---|---|---|---|
| Disponibilizar endpoint de saúde | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/HealthController.java` |
| Listar equipes | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/EquipeController.java` |
| Criar colaboradores com validação | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/ColaboradorController.java`, `src/main/java/br/com/sget/api/model/Colaborador.java` |
| Listar colaboradores | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/ColaboradorController.java` |
| Buscar colaborador por ID | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/ColaboradorController.java` |
| Atualizar e excluir colaboradores | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/ColaboradorController.java` |
| Criar e validar escalas com equipe e colaboradores | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/EscalaController.java`, `src/main/java/br/com/sget/api/dto/EscalaRequestDTO.java` |
| Listar e buscar escalas por ID | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/EscalaController.java` |
| Atualizar e excluir escalas | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/EscalaController.java` |
| Filtrar escalas por período, equipe ou colaborador | API | Vincular cartão/confirmar | `8549f5b` (agregado) | `src/main/java/br/com/sget/api/controller/EscalaController.java`, `src/main/java/br/com/sget/api/repository/EscalaRepository.java` |

## Testes e evidências de execução

Há um teste automatizado em `src/test/java/br/com/sget/api/PiiSgetApiApplicationTests.java`, que verifica se o contexto Spring inicia (`contextLoads`). Não foram encontrados testes de integração ou testes específicos dos endpoints nesta cópia. Este documento não afirma que a aplicação ou os endpoints foram executados durante esta análise.

Com PostgreSQL configurado, os comandos disponíveis no Windows são:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Para completar as evidências da entrega, anexar resultados reais da execução dos testes e capturas de tela ou respostas HTTP dos endpoints, com dados não sensíveis. Um teste de inicialização não substitui evidências de teste funcional de cada operação.

## Complementos necessários para fechar a entrega

- **Trello:** inserir o link do quadro e associar cada item do inventário acima ao cartão real, registrando ID/link e status visível no momento da entrega.
- **Interface (UI):** consultar o repositório `sget-ui` e acrescentar pelo menos oito tarefas concluídas com cartão do Trello, commit e evidência próprios. Este repositório contém apenas a API, portanto não comprova tarefas da interface.
- **Histórico:** se houver outros commits no GitHub que não estão presentes nesta cópia, registrar seus hashes, mensagens e links; associar cada tarefa ao commit correspondente somente após conferência.
- **Funcionamento:** anexar capturas ou respostas de testes executados contra a API e indicar ambiente/data, sem expor credenciais ou dados pessoais.
- **Entrega consolidada:** manter uma tabela única no documento final do grupo com colunas `Tarefa | Projeto (API/UI) | Status no Trello | Commit | Evidência`, preenchida com as informações verificadas em ambos os repositórios e no Trello.
