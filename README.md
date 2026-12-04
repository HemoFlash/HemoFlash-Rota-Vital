# Rota Vital — Gestão e Distribuição de Hemocomponentes na Rede de Sangue

> Projeto Integrador — 3º Semestre ADS · Squad **Tuguy**
> **Última atualização:** `02/12/2026 — Entrega final DDD`

---

## Sobre o projeto

**Rota Vital** é uma aplicação web que apoia a rede de sangue na gestão e distribuição de hemocomponentes entre hospitais.

O sistema gerencia o estoque por tipo e componente, recebe requisições dos hospitais, aloca bolsas compatíveis priorizando a validade (FEFO), calcula rotas entre hospitais considerando a modalidade de transporte, os limites demonstrativos de conservação do componente e a validade, e monitora periodicamente a temperatura de cada veículo em transporte.

> ⚠️ O projeto utiliza **exclusivamente dados sintéticos** (sem dados reais de doadores/pacientes — LGPD). A telemetria de temperatura/GPS é simulada e a compatibilidade ABO/Rh possui finalidade **didática**, não substituindo protocolos clínicos. Não há integração com sistemas oficiais da Hemorrede.

### Ficha do Projeto

| Campo | Descrição |
|---|---|
| **Problema central** | Garantir o componente certo (compatível e válido), no lugar certo, no tempo certo e na temperatura certa — evitando desabastecimento, descarte por vencimento e risco ao paciente. |
| **Produto esperado** | App web que gerencia estoque, recebe requisições hospitalares, aloca bolsas por compatibilidade + FEFO, calcula rotas entre hospitais respeitando a cadeia fria e a validade, e exibe painéis de estoque/demanda e monitoramento. |
| **Complexidade** | Média (escopo controlado: poucos componentes, grafo limitado, dados sintéticos). |
| **Limites de escopo** | Só dados sintéticos; telemetria simulada; compatibilidade ABO/Rh didática; grafo de rotas limitado; sem integração com sistemas oficiais. |

### Tecnologias Usadas

| Camada | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot |
| Frontend | HTML, CSS, Thymeleaf |
| Prototipação | Figma |
| Banco de dados | H2 (arquivo local, via Spring Data JPA) |
| Versionamento | Git / GitHub |
| CI/CD | GitHub Actions |

## Arquitetura DDD

A aplicação segue como **monólito modular**. O plano de domínio identifica Requisições Hospitalares e Compatibilidade/Alocação como core, apoiados por Estoque, Logística/Transporte, Monitoramento da Cadeia Fria, Inteligência Operacional e Identidade. Não foram criados microsserviços.

O agregado core de Alocação está separado por camadas em `back-end/src/main/java/com/rotavital/tuguy/contextos/alocacao/`: domínio puro, aplicação e apresentação. O adaptador de persistência fica junto ao contexto dono dos dados de estoque. Para os demais contextos, mantivemos os pacotes técnicos preexistentes como etapa incremental, em vez de uma movimentação ampla de arquivos; o mapeamento e essa diferença em relação ao plano estão em [docs/arquitetura](./docs/arquitetura/README.md).

Uma requisição informa tipo sanguíneo, componente e quantidade de bolsas (padrão 1 para compatibilidade com requisições já cadastradas). A raiz `Alocacao` rejeita violações e escolhe bolsas elegíveis por FEFO. Os testes unitários do agregado não dependem de Spring ou banco; o cenário Cucumber automatizado valida a seleção de duas bolsas entre três elegíveis.

Para executar os testes:

```bash
cd back-end
./mvnw -Dtest=AlocacaoTest,RunCucumberTest test
./mvnw clean verify
```

### Como rodar o projeto

**Pré-requisitos:** Java 21 (JDK). O Maven não precisa estar instalado — o projeto inclui o wrapper `mvnw`.

1. Clone o repositório e entre na pasta do back-end:
```bash
   git clone https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital.git
   cd Tuguy-Rota-Vital/back-end
```
2. Execute a aplicação:
```bash
   ./mvnw spring-boot:run
```
   (no Windows: `mvnw.cmd spring-boot:run`)

3. Acesse **http://localhost:8080/login**

4. Console do banco H2 (dados em `./data/users-db`): **http://localhost:8080/h2-console**
   - JDBC URL: `jdbc:h2:file:./data/users-db`
   - Usuário: `sa` · Senha: (em branco)

### Como rodar com Docker

Com o Docker e o Docker Compose instalados, na raiz do repositório execute:

```bash
cp .env.example .env
docker compose up -d --build
```

O Compose inicia a aplicação e o PostgreSQL; a aplicação aguarda o banco ficar saudável. A configuração usa as variáveis do `.env`, e o `.env` local não deve ser versionado. Consulte o estado dos serviços com `docker compose ps` e a saúde da aplicação em **http://localhost:8080/actuator/health**. Para encerrar, execute `docker compose down`.

### Demonstração do planejamento de rota (HU05)

1. Acesse **Hospitais** para consultar a rede ou cadastrar um hospital. Os hospitais de demonstração são cadastrados automaticamente. O sistema gera o código a partir das três primeiras letras do município e uma sequência de quatro dígitos (por exemplo, `REC0001`, `REC0002` ou `PET0001`).
2. Crie uma requisição e selecione o hospital de destino.
3. Cadastre uma bolsa informando em qual hospital ela está no estoque; depois, aloque-a à requisição.
4. No painel ou na tela de alocação, clique em **Planejar rota** e escolha transporte refrigerado ou não refrigerado.

O sistema calcula a rota entre o hospital de estoque da bolsa e o destino da requisição usando distâncias sintéticas em [PlanejamentoRotaService.java](./back-end/src/main/java/com/rotavital/tuguy/service/PlanejamentoRotaService.java). A rede inclui cinco hospitais do Recife — Real Hospital Português, Hospital da Restauração, Hospital Santa Joana, Hospital Esperança e IMIP — conectados entre si pelas distâncias estimadas fornecidas; também há ligações estimadas de cada um com Olinda, Caruaru e Petrolina. A antiga unidade genérica “Hospital Recife” é migrada para o Real Hospital Português, preservando as bolsas associadas. Os demais limites de transporte são demonstrativos por componente/modalidade — hemácias: 24 h refrigerado/2 h não refrigerado; plasma: 12 h/1 h; plaquetas: 6 h/1 h — e também se considera a validade cadastrada. Todas as distâncias e limites são sintéticos, não clínicos, e não substituem protocolos de transporte ou validação da cadeia fria. Na tela **Monitoramento de temperatura**, registre cada veículo ao iniciar o transporte e conclua-o ao chegar ao destino. Cada veículo ativo recebe uma leitura sintética própria a cada 10 segundos; isso não representa monitoramento por sensores reais nem a temperatura individual de cada bolsa.

---

## Equipe

| Integrante | Área/Papel no PI | E-mail (@cesar.school) |
|---|---|---|
| Dilvanir Aline Alves de Melo | Desenvolvedora | `dacm@cesar.school` |
| Emanoel Alesandro da Silva | Desenvolvedor | `eas3@cesar.school` |
| Marcio Aureliano da Silva | Desenvolvedor | `maps@cesar.school` |
| Maria Larysse Yasmin Lira | Desenvolvedora | `mlylp@cesar.school` |
| Pedro Pessoa de Albuquerque | Desenvolvedor | `ppan@cesar.school` |
| Vitória Gabrielly Silva | Líder, Desenvolvedora | `vggs@cesar.school` |

**Membros anteriores / que saíram do grupo:** Nenhuma alteração até o momento.
---
| Ana Beatriz da Costa | Desenvolvedora | `abblc@cesar.school` |
- Saiu do grupo pois está pagando a cadeira com outro professor, portanto está com outro modo de avaliação.

## Repositório e links úteis

- **Repositório:** https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital
- **Ambiente/deploy:** https://hemoflash-rota-vital.onrender.com/ (deploy automático ao receber push em `main`)
- **Quadro de acompanhamento:** https://algs2.atlassian.net/jira/software/c/projects/PI3E3/boards/10 (colunas: Squad | Disciplina | Entrega | Unidade | Semana prevista | Status | Dependências | Riscos | Observações)
- **Planejamento oficial:** `Planejamento_Projeto_Integrador_3.pdf`

---

## Roadmap Geral (Projeto 3)

| Semana | Foco | Disciplinas | Status |
|---|---|---|---|
| 1 | Kickoff do PI e organização das squads | Todas | ✅ |
| 2–3 | Modelagem do domínio e escopo de dados/algoritmos | POO, AED, RSD | ✅ |
| 4–5 | Setup de infraestrutura e início dos algoritmos | SO, RSD, AED | ✅ |
| 6–7 | Primeira sprint — convergência das entregas U1 | Todas | ✅ |
| **8–9** | **Fechamento e checkpoint da Entrega U1** | Todas | ✅ |
| 10–11 | Replanejamento U2 + compatibilidade/integração | POO, AED | ☐ |
| 12–13 | Telemetria, concorrência e painéis | SO, RSD, EST | ☐ |
| 14–15 | Consolidação integrada + preparação da apresentação | Todas | ☐ |
| **16–17** | **Apresentação final e avaliação de processo/colaboração** | Todas | ☐ |

---

## Entregas por Disciplina

> Cada disciplina tem sua própria seção abaixo, com uma subseção **por entrega**, contendo o checklist de itens pedidos e os **links diretos** dos artefatos correspondentes (documentos, protótipos, vídeos, prints). Isso garante que cada professor/monitor encontre rapidamente o material da sua matéria.

### 🩸 POO (Programação Orientada a Objetos)

#### Entrega 01 — 31/08 ✅
- [x] Histórias de usuário (mínimo 7, escritas em `.md`, com detalhes de negócio) → [`docs/historias-usuario.md`](./docs/historias-usuario.md)
- [x] Cenários de aceitação em BDD (Dado-Quando-Então) para cada história → incluídos no mesmo documento acima
- [x] Protótipo Lo-Fi no Figma (mínimo 5 histórias) → [Acessar protótipo](https://www.figma.com/design/U21MRJxsocn9mvfMPw5yEj/Rota-Vital?node-id=0-1&p=f&t=Qi3l1zU3RWARUcw2-0)
- [x] Screencast apresentando o protótipo, explicando cada história (áudio/legenda) → [Assistir no YouTube](https://youtu.be/VXIJSzfzIQQ)

**Histórias mapeadas no protótipo:** HU08 (Login/Cadastro), HU01 (Estoque), Lista de Bolsas, Detalhe da Bolsa, Cadastro de Bolsa, Lista de Doações, Cadastro de Doação, Dashboard.

#### Entrega 02 — 21/09 ✅
- [x] Ao menos 2 histórias implementadas (com descrição formato POST-IT em "Histórias implementadas" abaixo)
- [x] Modelo de domínio documentado (diagrama de classes) → [`docs/diagrama-classes.png`](./docs/diagrama-classes.png) · [fonte editável (.mmd)](./docs/diagrama-classes.mmd)
- [x] Commits frequentes (mínimo semanais) direto na `main`
- [x] Issue/bug tracker do GitHub atualizado (print anexado)
- [x] Screencast do sistema funcionando (uso) —> [Acessar screencast](https://youtu.be/x03UCdjJq5I)
- [x] Screencast da explicação do código —> [Acessar screencast](https://youtu.be/x03UCdjJq5I)

**Modelo de domínio (entidades, atributos, relacionamentos e cardinalidade):**

![Diagrama de classes — Rota Vital](./docs/diagrama-classes.png)

- Fonte editável: [`docs/diagrama-classes.mmd`](./docs/diagrama-classes.mmd) — abra em [mermaid.live](https://mermaid.live) para ajustar.

- Regras de negócio no formato regra → serviço/método → exceção → HU de origem: [`Regra de negócio — Rota Vital`](docs/regras-de-negocio.md)

**Histórias implementadas nesta entrega:**
*(preencher no formato: "Como [usuário], eu gostaria de [ação], para [valor]")*
> **HU08 — Cadastrar e acessar o aplicativo**
> Como usuário, eu gostaria de realizar meu cadastro utilizando meu e-mail de trabalho e acessar minha conta por meio de login, para que eu possa utilizar o aplicativo.

> **HU02 — Registrar requisição hospitalar**
> Como funcionário do hemocentro, eu gostaria de registrar requisições de hemocomponentes realizadas pelos hospitais, para que eu possa organizar o atendimento das solicitações.

**Issue/bug tracker:**

![Issues do projeto no GitHub](./docs/prints/issues-entrega-02.png)
[Acessar Issues no GitHub](https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital/issues)

#### Entrega 03 — 19/10 ✅
- [x] Mais 2 histórias implementadas (descrição formato POST-IT abaixo)
- [x] Commits frequentes (mínimo semanais)
- [x] Screencast do sistema funcionando com as novas histórias  — [Acessar screencast PARTE 1](https://youtu.be/IahHX3jv77I)
- [x] Screencast da explicação do código das novas histórias - [Acessar screencast PARTE 2](https://youtu.be/Tu8iwwz41mw)
- [x] Issue/bug tracker atualizado (print anexado)

**Histórias implementadas nesta entrega:**
*(preencher no formato: "Como [usuário], eu gostaria de [ação], para [valor]")*
> **HU03 — Alocar hemocomponentes priorizando a validade**
> Como funcionário do hemocentro, eu gostaria de alocar bolsas compatíveis com a requisição hospitalar priorizando aquelas com menor prazo de validade, para que eu possa reduzir o descarte de hemocomponentes por vencimento.

> **HU04 — Consultar compatibilidade ABO/Rh**
> Como funcionário do hemocentro, eu gostaria de consultar a compatibilidade ABO/Rh entre a requisição e as bolsas disponíveis, para que eu possa selecionar hemocomponentes compatíveis de forma adequada.

**Issue/bug tracker:**

![Issues do projeto no GitHub](./docs/prints/issues-entrega-03.png)
[Acessar Issues no GitHub](https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital/issues)

#### Entrega 04 — 09/11 ✅
- [x] Histórias restantes implementadas (mínimo 2, descrição formato POST-IT abaixo)
- [x] Commits frequentes (mínimo semanais)
- [x] Screencast do uso do sistema (ênfase nas novas histórias) — [Acessar screencast](https://youtu.be/t9CTpYtR_tg)
- [x] Screencast da explicação do código — [Acessar screencast](https://youtu.be/t9CTpYtR_tg)
- [x] Issue/bug tracker atualizado (print anexado)

![Issues do projeto no GitHub](./docs/prints/issues-entrega-04.png)
[Acessar Issues no GitHub](https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital/issues)

**Histórias implementadas nesta entrega:**
> **HU05 — Alocar hemocomponentes priorizando a validade**
> Como responsável pela distribuição, eu gostaria de calcular a rota de menor tempo entre o hemocentro e o hospital da requisição, considerando o prazo de entrega e a cadeia fria, para que eu despache as bolsas sabendo que elas chegam dentro do prazo e sem exceder o tempo de transporte permitido.

> **HU06 — Consultar compatibilidade ABO/Rh**
> Como responsável pelo monitoramento, eu gostaria de acompanhar em um painel a temperatura de cada transporte de hemocomponentes, para que eu identifique em minutos uma carga fora da faixa e proteja a cadeia fria.

> **HU07 — Acompanhar indicadores da rede**
>  Como gestor da rede de sangue, eu gostaria de visualizar indicadores de estoque e de demanda por hemocomponente, para que eu perceba cedo a falta de algum tipo sanguíneo e decida onde agir antes que uma requisição deixe de ser atendida.

#### Apresentação Final — 09/11 a 13/11 ☐
- [ ] Vídeo/apresentação de até 8 min cobrindo: problema, solução, fluxo de trabalho, ferramentas, lições aprendidas, demonstração do produto — link:

---

### 🧮 AED (Algoritmos e Estruturas de Dados)

#### Unidade 1 (fecha semana 8–9) ✅
- [x] Implementação das estruturas de estoque (lista), requisições (fila) e, se aplicável, histórico de operações (pilha), com alocação manual de memória (malloc/free) e manipulação explícita de ponteiros.
- [x] Reimplementação das mesmas estruturas, prontas para serem consumidas pela aplicação de POO (Spring Boot).
- [x] Para cada estrutura, um parágrafo explicando por que a versão Java corresponde à lógica da versão em C/C++ — não uma descrição genérica, mas uma justificativa amarrada ao código real que o aluno escreveu.
- [x] Modelagem de domínio (entidades e estruturas escolhidas corretamente, com justificativa)
- [x] Operações básicas funcionando (inserir, remover, consultar) e testadas
- [x] Código pronto para integração (documentado, sem dependências fixas que travem o consumo pela aplicação)
- [x] Qualidade e coerência da tradução comentada entre C/C++ e Java.

- Links dos artefatos:

#### Unidade 2 (fecha semana 15–16) 🟡
- [x] Implementação da lógica de roteirização (busca de vizinho mais próximo), priorização FEFO (inserção ordenada), índice de estoque por hash e compatibilidade ABO/Rh (matriz de compatibilidade).
- [x] Reimplementação de todos esses algoritmos em C/C++ e Java, com a versão Java integrada ao Spring Boot.
- [x] Mesma lógica da U1, cobrindo agora os quatro algoritmos da Unidade 2.
- [x] Para cada algoritmo, a complexidade declarada e justificada com base na implementação real.
- [x] Compatibilidade ABO/Rh implementada corretamente via matriz, com casos de teste cobrindo compatibilidade e incompatibilidade.
- [x] Integração: hash + compatibilidade + FEFO na consulta e alocação; rota + validade no planejamento.
- [x] Análise de complexidade correta e justificada em [`docs/entrega-02-complexidade.md`](./docs/entrega-02-complexidade.md).
- [x] Qualidade e coerência da tradução comentada entre C/C++ e Java em [`docs/entrega-02-traducao-c-java.md`](./docs/entrega-02-traducao-c-java.md).

- Links dos artefatos:
  - Hash C: [`EspalhamentoHash.c`](./back-end/src/main/c/EspalhamentoHash.c)
  - FEFO C: [`fefo_prioridade.c`](./back-end/src/main/c/fefo_prioridade.c)
  - Compatibilidade C: [`CompatibilidadeABO.c`](./back-end/src/main/c/CompatibilidadeABO.c)
  - Roteirização C: [`RoteirizacaoVizinhoEDijkstra.c`](./back-end/src/main/c/RoteirizacaoVizinhoEDijkstra.c)
  - Testes C do hash e das rotas: [`EspalhamentoHashTest.c`](./back-end/src/main/c/EspalhamentoHashTest.c) · [`RoteirizacaoTest.c`](./back-end/src/main/c/RoteirizacaoTest.c)
  - Hash Java: [`EspalhamentoHash.java`](./back-end/src/main/java/com/rotavital/tuguy/service/EspalhamentoHash.java)
  - Vizinho mais próximo Java: [`RoteamentoVizinhoMaisProximoService.java`](./back-end/src/main/java/com/rotavital/tuguy/service/RoteamentoVizinhoMaisProximoService.java)
  - Testes Java de hash/compatibilidade e vizinho mais próximo: [`EspalhamentoHashTest.java`](./back-end/src/test/java/com/rotavital/tuguy/service/EspalhamentoHashTest.java) · [`ConsultaHashCompatibilidadeTest.java`](./back-end/src/test/java/com/rotavital/tuguy/service/ConsultaHashCompatibilidadeTest.java) · [`RoteamentoVizinhoMaisProximoServiceTest.java`](./back-end/src/test/java/com/rotavital/tuguy/service/RoteamentoVizinhoMaisProximoServiceTest.java)
  - Fluxo integrado: [`entrega-02-integracao.md`](./docs/entrega-02-integracao.md)

---

### 📊 EST (Estatística)

#### Unidade 1 ☐
- [ ] Indicadores + análise descritiva + painel inicial
- Links dos artefatos:

#### Unidade 2 ☐
- [ ] Análise probabilística (desabastecimento, descarte) + painel consolidado
- Links dos artefatos:

---

### 🖥️ SO (Sistemas Operacionais)

#### Unidade 1 ✅
- [ ] Pipeline CI/CD + primeiro deploy
- [x] Threads em processo real — ordenação de requisições por prioridade (sequencial × threads × virtual threads)
- Links dos artefatos:
  - Serviço: [`ordenacaorequisicaoservice.java`](./back-end/tuguy/src/main/java/com/rotavital/tuguy/ordenacao/ordenacaorequisicaoservice.java)
  - Endpoint REST: [`ordenacaocontroller.java`](./back-end/tuguy/src/main/java/com/rotavital/tuguy/controller/ordenacaocontroller.java)
  - Como rodar o benchmark: [`docs/como-rodar-benchmark-ordenacao.md`](./docs/como-rodar-benchmark-ordenacao.md)
  - Análise (Big-O, threads, Amdahl): [`docs/analise-ordenacao-threads.md`](./docs/analise-ordenacao-threads.md)

#### Unidade 2 ☐
- [ ] Arquitetura em 3 cenários + orçamento + sincronização
- Links dos artefatos:

---

### 🌐 RSD (Redes e Sistemas Distribuídos)

#### Unidade 1 ✅
- [x] Diagrama de topologia + requisitos de rede
- [x] Protocolos/APIs definidos
- Links dos artefatos:

#### Unidade 2 ☐
- [ ] Benchmarking (latência/vazão/erros) + painel de rede + plano de migração
- Links dos artefatos:

---

## Status por Disciplina (atualizar semanalmente)

| Disciplina | Entrega em foco | Status | Bloqueios | Próximo passo |
|---|---|---|---|---|
| POO | Entrega 01 | 🟢 | — | Iniciar implementação (Entrega 02) |
| AED | Unidade 1 | 🔴/🟡/🟢 | | |
| EST | Unidade 1 | 🔴/🟡/🟢 | | |
| SO | Unidade 1 | 🔴/🟡/🟢 | | |
| RSD | Unidade 1 | 🔴/🟡/🟢 | | |

🟢 no prazo · 🟡 atenção · 🔴 bloqueado/atrasado

---

## Riscos Ativos

| Risco | Impacto | Mitigação em andamento |
|---|---|---|
| App virar CRUD sem integração dos algoritmos | Alto | |
| Grafo de rotas grande demais | Médio | |
| Compatibilidade ABO/Rh simplista | Médio | |
| Deploy/CI-CD deixado para o fim | Alto | |
| Telemetria/painéis desconectados do app | Médio | |

---

## Checkpoints de Comunicação Docente

- Reunião quinzenal Projeto ↔ disciplinas técnicas: semanas 3, 5, 7, 9, 11, 13, 15
- Checkpoint de integração U1: semana 8–9 · U2: semana 15–16

---

## Estrutura de pastas sugerida no repositório
```
/docs
  historias-usuario.md      # Histórias de usuário + critérios BDD (POO)
  diagrama-classes.png      # Diagrama de classes do modelo de domínio (POO — U1)
  diagrama-classes.mmd      # Código-fonte Mermaid do diagrama (editável)
  /prints                   # Prints do issue/bug tracker, telas etc.
/src                         # Código-fonte da aplicação Spring Boot
README.md                    # Este arquivo
```


## Estratégia de Testes — E2 TDD

### Planejamento e Release 1

O planejamento da Release 1, incluindo backbone, histórias de usuário, tarefas, critérios de aceitação e cenários BDD, está documentado no [Story Map](boarddocs/story-map.md).

A Release 1 prioriza três histórias:

1. Cadastrar requisições de sangue com tipo sanguíneo e prioridade.
2. Consultar bolsas compatíveis com o tipo sanguíneo solicitado.
3. Alocar bolsas respeitando a regra FEFO (*First Expired, First Out*) e evitando dupla alocação.

### Estratégia de testes por nível

**Testes unitários:** verificam regras de negócio isoladas, incluindo a matriz de compatibilidade ABO/Rh para hemácias, rejeição de tipos sanguíneos inválidos e ordenação de bolsas pela regra FEFO.

**Testes de integração:** utilizam Spring Boot, MockMvc e banco H2 em memória para verificar operações com requisições, bolsas, consultas e alocações.

**Testes de aceitação:** o cenário Gherkin automatizado de Alocação está em `back-end/src/test/resources/features/alocacao/alocacao-fefo.feature` e é executado pelo Cucumber durante `mvn clean verify`.

### Priorização baseada em riscos

| Prioridade | Risco | Estratégia |
|---|---|---|
| Crítica | Apresentar uma bolsa incompatível com o receptor | Testes da matriz ABO/Rh e de filtragem de bolsas |
| Alta | Alocar uma bolsa já utilizada em outra requisição | Teste de integração da prevenção de dupla alocação |
| Alta | Priorizar uma bolsa com validade posterior, contrariando FEFO | Testes unitários de ordenação e seleção FEFO |
| Média | Registrar dados incorretos ou duplicados | Testes de cadastro, validação e persistência |

Essa priorização considera o impacto potencial de uma falha sobre a segurança das decisões de alocação e a integridade dos registros.

### Integração contínua e qualidade

O repositório utiliza GitHub Actions para executar a compilação e os testes Maven em eventos de *push* e *pull request*, conforme o arquivo `.github/workflows/ci.yml`.

O Pull Request #18 contém as alterações de documentação e testes desta etapa. A execução bem-sucedida da CI demonstra que o pipeline concluiu suas verificações, mas não substitui a evidência de um ciclo TDD Red → Green.

A configuração da proteção da branch `main`, exigindo verificações bem-sucedidas antes do merge, depende das permissões de administração do repositório e deve ser comprovada separadamente.

### Limitações e lacunas de cobertura

- A cobertura percentual de código ainda não foi mensurada por uma ferramenta específica, como JaCoCo.
- A execução bem-sucedida da CI não comprova que todas as regras foram originalmente implementadas seguindo TDD.
- Ainda é necessária evidência cronológica de pelo menos um ciclo Red → Green, com teste falhando antes da implementação e passando após a correção.
- O sistema é um projeto acadêmico e seus testes não constituem validação clínica ou autorização para uso em decisões transfusionais reais.

### Uso de inteligência artificial

Foi utilizado o **Copilot SDK no VS Code** (IA generativa) para analisar os requisitos e o código, apoiar a estruturação da refatoração DDD, implementar testes unitários e o cenário Cucumber e atualizar a documentação.

As alterações foram verificadas por `./mvnw clean verify` e revisão do diff. O workflow também está configurado para comparar o SHA publicado no Render e consultar o healthcheck após o deploy em `main`; esse smoke test remoto só será executado quando a alteração for enviada à branch. O resultado automatizado não substitui a revisão e a responsabilidade da equipe pela entrega.


## Evidências do ciclo TDD — RED → GREEN

Foi aplicado o desenvolvimento orientado a testes (TDD) à regra de disponibilidade de bolsas de hemocomponentes, com commits separados para o teste e para a implementação.

### RED — Teste falhando

Criamos o teste `bolsaVinculadaARequisicaoNaoDeveEstarDisponivel()`, que verifica se uma bolsa já vinculada a uma requisição é considerada indisponível para novas alocações.

O teste falhou inicialmente porque o método `estaDisponivel()` não verificava a existência de uma requisição associada.

**Resultado:** 22 testes executados, 1 falha.

**Evidência:** [Execução RED no GitHub Actions](https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital/actions/runs/39873676256)

### GREEN — Implementação e validação

Atualizamos o método `estaDisponivel()` para exigir também que `requisicao == null`.

Em seguida, ajustamos os dados de preparação de um teste de integração existente, que cadastrava bolsas vinculadas como se estivessem disponíveis para alocação.

Após essas alterações, a execução do pipeline foi concluída com sucesso.

**Resultado:** pipeline Maven `clean verify` aprovado.

**Evidência:** [Execução GREEN no GitHub Actions](https://github.com/Vitoria-Gabrielly-DEV/Tuguy-Rota-Vital/actions/runs/39875683316)

### Regra de negócio validada

Uma bolsa somente pode ser considerada disponível para alocação quando:

- Possui status `DISPONIVEL`;
- Possui data de validade válida e não está vencida;
- Não está vinculada a nenhuma requisição.

Esse ciclo demonstra a identificação de uma falha por meio de teste automatizado, sua correção no código de produção e a validação pela integração contínua.
