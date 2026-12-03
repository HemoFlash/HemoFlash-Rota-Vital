# Arquitetura DDD — Rota Vital

## Decisão arquitetural

O sistema continua sendo um monólito modular Spring Boot. A proposta de seis bounded contexts e dois contextos core foi mantida como mapa de domínio; microsserviços, filas e banco por serviço não foram introduzidos.

| Bounded context | Papel | Localização atual |
|---|---|---|
| Requisições Hospitalares | Registrar e acompanhar solicitações | `controller/requisicaocontroller`, `service/requisicaoservice`, `model/requisicao`, `repository/requisicaorepository` |
| Compatibilidade e Alocação (core) | Validar compatibilidade, selecionar e confirmar bolsas FEFO | `contextos/alocacao` |
| Estoque | Manter disponibilidade e cadastro das bolsas | `model/bolsahemocomponente`, `service/bolsahemocomponenteservice`, `repository/bolsahemocomponenterepository`; adaptador em `contextos/estoque/infrastructure` |
| Logística e Transporte | Hospitais, rotas e planejamento de entrega | `model/hospital`, `model/PlanejamentoRota`, `service/hospitalservice`, `service/PlanejamentoRotaService` |
| Monitoramento da Cadeia Fria | Leituras e estado dos veículos | `model/veiculotransporte`, `service/monitoramentotemperaturaservice` |
| Inteligência Operacional | Indicadores de estoque e demanda | `service/indicadoresredeservice` |
| Genéricos: Identidade | Cadastro e autenticação | `model/user`, `service/userservice`, `controller/usercontroller` |

### Camadas implementadas no core

```text
com.rotavital.tuguy.contextos.alocacao
├── domain          Alocacao, ItemAlocado e objetos de valor
├── application     AlocacaoService e porta BolsasAlocacaoPort
└── presentation    AlocacaoController

com.rotavital.tuguy.contextos.estoque.infrastructure
└── BolsaAlocacaoAdapter  Implementa a porta usando o repositório do próprio Estoque
```

O domínio de Alocação não importa Spring, JPA, controllers nem repositórios. A comunicação com Estoque acontece pela porta `BolsasAlocacaoPort`; a referência da requisição é obtida pela API de aplicação de Requisições. O adaptador bloqueia as linhas do estoque durante a confirmação para impedir que duas requisições aloquem simultaneamente a mesma bolsa.

`Alocacao` é a raiz do agregado. Ela é o único ponto que confirma itens e aplica as invariantes: disponibilidade, validade, compatibilidade, componente, ausência de duplicidade, quantidade solicitada e ordem FEFO. `TipoSanguineo`, `Componente`, `Validade` e `Quantidade` são objetos de valor imutáveis e validados na criação.

### Diferença em relação ao plano

Para reduzir o risco de uma migração extensa antes da entrega, os contextos preexistentes ainda mantêm parte da estrutura técnica compartilhada (`controller`, `model`, `repository` e `service`), em vez de todos terem sido movidos para subpacotes próprios. Essa diferença é intencional e está registrada aqui; o core de Alocação é o primeiro contexto organizado integralmente por camada. Rotas e migrações entre Hospitais, Requisições e Estoque usam serviços de aplicação, sem o serviço de Logística consultar diretamente os repositórios dessas áreas. Os dados continuam sintéticos e o modelo não tem finalidade clínica.

## BDD e TDD

- Cenário Gherkin: `back-end/src/test/resources/features/alocacao/alocacao-fefo.feature`.
- Steps: `back-end/src/test/java/com/rotavital/tuguy/contextos/alocacao/bdd/AlocacaoSteps.java`.
- Testes unitários puros do agregado e dos objetos de valor: `back-end/src/test/java/com/rotavital/tuguy/contextos/alocacao/domain/AlocacaoTest.java`.
- Os testes do domínio não inicializam Spring nem acessam banco.

Na pasta `back-end`, execute:

```bash
./mvnw -Dtest=AlocacaoTest,RunCucumberTest test
./mvnw clean verify
```

## CI, deploy e smoke test

O GitHub Actions executa `clean verify` em pushes e pull requests para `main`/`master`. A branch `main` está conectada ao deploy automático do Render. O build Docker também executa `mvn clean verify`; assim, um teste vermelho impede a imagem de produção de ser criada. Após os testes, o workflow espera a versão correspondente ao SHA do push e verifica o healthcheck do Render.

O endpoint `/actuator/info` expõe somente o SHA de deploy fornecido por `RENDER_GIT_COMMIT`; não publica as demais variáveis de ambiente.
