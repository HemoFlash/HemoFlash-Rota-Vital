# Observabilidade — HemoFlash Rota Vital

Infraestrutura de observabilidade do projeto **HemoFlash — Rota Vital**, desenvolvida para monitorar a aplicação, acompanhar métricas de infraestrutura, centralizar logs e permitir o rastreamento de requisições.

A solução utiliza Docker Compose para orquestração dos serviços, Prometheus para coleta de métricas, Grafana para visualização, Node Exporter e cAdvisor para monitoramento de infraestrutura, Grafana Alloy e Loki para coleta e armazenamento de logs e Grafana Tempo para rastreamento distribuído.

**Repositório:** https://github.com/HemoFlash/HemoFlash-Rota-Vital

---

## 1. Arquitetura da solução

A infraestrutura é composta pelos seguintes serviços:

| Componente | Tecnologia | Responsabilidade |
|---|---|---|
| Aplicação | Spring Boot | Executar as funcionalidades do Rota Vital e disponibilizar métricas e logs. |
| Actuator | Spring Boot Actuator / Micrometer | Expor informações de saúde e métricas da aplicação. |
| Prometheus | Prometheus 3.5.0 | Coletar e armazenar métricas da aplicação e da infraestrutura. |
| Node Exporter | Node Exporter 1.9.1 | Expor métricas do ambiente de execução do Docker. |
| cAdvisor | cAdvisor 0.52.1 | Monitorar recursos utilizados pelos contêineres. |
| Grafana | Grafana 12.1.0 | Consultar e visualizar métricas, logs e traces. |
| Alloy | Grafana Alloy | Descobrir contêineres e encaminhar seus logs ao Loki. |
| Loki | Grafana Loki 3.5.1 | Armazenar e consultar registros de log. |
| Tempo | Grafana Tempo 2.8.0 | Receber, armazenar e disponibilizar traces. |

Os serviços são organizados em uma rede Docker denominada `observabilidade`, permitindo a comunicação interna por meio dos nomes dos serviços.

### Fluxo de dados

- **Métricas da aplicação:** Spring Boot Actuator → Prometheus → Grafana.
- **Métricas do ambiente:** Node Exporter e cAdvisor → Prometheus → Grafana.
- **Logs:** contêineres Docker → Alloy → Loki → Grafana.
- **Traces:** aplicação Spring Boot → OTLP → Tempo → Grafana.
- **Correlação:** logs do Loki relacionados aos traces do Tempo por meio do `traceId`, quando a instrumentação, os identificadores nos logs e os campos derivados estiverem configurados e validados.

---

## 2. Pré-requisitos

Para executar o ambiente, são necessários:

- Windows 10 ou superior, com Docker Desktop e backend Linux/WSL2 configurado.
- Docker Desktop instalado e em execução.
- Docker Compose v2 ou compatível.
- Git instalado.
- Acesso ao repositório do projeto.
- Conexão com a internet para baixar as imagens Docker e resolver dependências durante a construção.

### 2.1 Clonar o repositório

Abra o PowerShell e execute:

```powershell
git clone https://github.com/HemoFlash/HemoFlash-Rota-Vital.git

cd HemoFlash-Rota-Vital
```

Caso o repositório já esteja clonado, entre diretamente na pasta do projeto.

### 2.2 Configurar as variáveis de ambiente

Na raiz do projeto, existe o arquivo `.env.example`, utilizado como modelo das variáveis necessárias ao Grafana.

Crie o arquivo `.env` a partir do modelo:

```powershell
Copy-Item .env.example .env
```

Abra o arquivo `.env` e configure uma senha forte e exclusiva para o administrador do Grafana.

Exemplo:

```env
GRAFANA_ADMIN_USER=admin
GRAFANA_ADMIN_PASSWORD=SUBSTITUA_POR_UMA_SENHA_FORTE
```

O valor acima é apenas ilustrativo. Não utilize uma senha pública ou padrão em ambientes acessíveis por outras pessoas.

O arquivo `.env` contém informações privadas e não deve ser enviado ao GitHub. Somente o `.env.example`, sem credenciais reais, deve permanecer versionado.

---

## 3. Inicialização da infraestrutura

Todos os comandos devem ser executados na raiz do repositório, onde está localizado o `docker-compose.yml`.

### 3.1 Construir e iniciar os serviços

```powershell
docker compose up -d --build
```

Esse comando constrói a imagem da aplicação e inicia os serviços definidos no Docker Compose em segundo plano.

### 3.2 Verificar os contêineres

```powershell
docker compose ps
```

Os seguintes serviços devem estar em execução:

- `rota-vital-app`
- `rota-vital-prometheus`
- `rota-vital-grafana`
- `rota-vital-node-exporter`
- `rota-vital-cadvisor`
- `rota-vital-loki`
- `rota-vital-tempo`
- `rota-vital-alloy`

O estado esperado é `Up` ou `running`, conforme a versão do Docker.

### 3.3 Consultar os logs dos serviços

Para consultar os registros de todos os serviços:

```powershell
docker compose logs --tail=100
```

Para acompanhar os logs da aplicação:

```powershell
docker compose logs -f app
```

Para acompanhar o Prometheus:

```powershell
docker compose logs -f prometheus
```

Para acompanhar o Grafana:

```powershell
docker compose logs -f grafana
```

Para acompanhar a coleta de logs:

```powershell
docker compose logs -f alloy
```

Para acompanhar o Loki:

```powershell
docker compose logs -f loki
```

Para acompanhar o Tempo:

```powershell
docker compose logs -f tempo
```

Para interromper o acompanhamento em tempo real, pressione `Ctrl + C`.

### 3.4 Reiniciar um serviço específico

Exemplo para reiniciar o Grafana:

```powershell
docker compose restart grafana
```

Para reconstruir a aplicação após alterações no código:

```powershell
docker compose up -d --build app
```

Para recriar o Grafana após alterações em seus arquivos de provisionamento:

```powershell
docker compose up -d --force-recreate grafana
```

Não utilize `docker compose down -v` como procedimento comum de reinicialização, pois a opção `-v` remove volumes nomeados e pode apagar dados persistentes.

---

## 4. Serviços, endereços e portas

Os serviços utilizam endereços internos na rede Docker. Somente algumas portas estão publicadas no host pelo `docker-compose.yml`.

| Serviço | Endereço interno | Acesso local no host |
|---|---|---|
| Aplicação Rota Vital | `http://app:8080` | http://localhost:8080 |
| Actuator Health | `http://app:8080/actuator/health` | http://localhost:8080/actuator/health |
| Actuator Prometheus | `http://app:8080/actuator/prometheus` | http://localhost:8080/actuator/prometheus |
| Prometheus | `http://prometheus:9090` | http://localhost:9090 |
| Grafana | `http://grafana:3000` | http://localhost:3000 |
| Node Exporter | `http://node-exporter:9100/metrics` | Não publicado |
| cAdvisor | `http://cadvisor:8080/metrics` | Não publicado |
| Loki | `http://loki:3100` | Não publicado |
| Tempo API | `http://tempo:3200` | Não publicado |
| Tempo OTLP HTTP | `http://tempo:4318` | Não publicado |
| Tempo OTLP gRPC | `http://tempo:4317` | Não publicado |
| Alloy | Porta interna 12345 | Não publicado |

**Observações importantes:**

- A aplicação, Prometheus e Grafana são publicados no host vinculados a `127.0.0.1`.
- Node Exporter, cAdvisor, Loki, Tempo e Alloy não possuem portas publicadas no host na configuração atual.
- O cAdvisor utiliza a porta interna 8080, independente da porta 8080 da aplicação.
- Os endereços `app`, `prometheus`, `grafana`, `loki` e `tempo` são nomes DNS internos da rede Docker. Não devem ser substituídos por `localhost` nas configurações de comunicação entre contêineres.
- A porta 3001 não faz parte da configuração principal deste Docker Compose.

---

## 5. Monitoramento de métricas

### 5.1 Métricas da aplicação

A aplicação utiliza Spring Boot Actuator e Micrometer para disponibilizar métricas.

O endpoint utilizado pelo Prometheus é:

```text
/actuator/prometheus
```

Acesso local:

http://localhost:8080/actuator/prometheus

O endpoint disponibiliza informações como:

- Uso de memória da JVM.
- Quantidade de threads.
- Tempo de execução da aplicação.
- Requisições HTTP.
- Métricas de processamento.
- Indicadores de desempenho disponibilizados pelo Micrometer.

A identificação das métricas utiliza a tag de aplicação configurada como:

```properties
management.metrics.tags.application=${spring.application.name}
```

O nome da aplicação definido no projeto é `tuguy`.

### 5.2 Configuração do Prometheus

O arquivo responsável pela configuração dos alvos de coleta é:

```text
prometheus/prometheus.yml
```

O intervalo de coleta está configurado para 15 segundos.

Os jobs definidos são:

| Job | Target | Métricas coletadas |
|---|---|---|
| hemo-flash | `app:8080` | Métricas da aplicação Spring Boot |
| node-exporter | `node-exporter:9100` | Métricas do ambiente de execução |
| cadvisor | `cadvisor:8080` | Métricas dos contêineres |

Para acessar a interface:

http://localhost:9090

Para verificar os alvos de coleta:

**Status → Targets**

Os três jobs devem apresentar estado `UP` para que a coleta seja considerada operacional.

### 5.3 Exemplos de consultas PromQL

Uso de memória da JVM:

```promql
jvm_memory_used_bytes
```

Threads ativas:

```promql
jvm_threads_live_threads
```

Requisições HTTP:

```promql
http_server_requests_seconds_count
```

Tempo de atividade:

```promql
process_uptime_seconds
```

As consultas devem ser ajustadas de acordo com as séries efetivamente disponíveis no Prometheus.

### 5.4 Métricas de infraestrutura

O Node Exporter disponibiliza métricas do ambiente de execução do Docker.

O cAdvisor disponibiliza métricas relacionadas ao consumo de recursos dos contêineres, incluindo CPU e memória.

Exemplo de consulta de CPU dos contêineres:

```promql
sum by (id) (
  rate(container_cpu_usage_seconds_total{id!="/",id!="/docker"}[5m])
)
```

Exemplo de consulta de memória dos contêineres:

```promql
sum by (id) (
  container_memory_working_set_bytes{id!="/",id!="/docker"}
)
```

Os resultados dependem das métricas e dos labels efetivamente expostos pelo cAdvisor.

No Windows com Docker Desktop, as métricas do Node Exporter representam o ambiente Linux utilizado pelo Docker Desktop, não necessariamente todos os indicadores do hardware Windows.

### 5.5 Métricas de negócio

Métricas específicas do negócio podem ampliar o monitoramento das funcionalidades do Rota Vital.

Exemplos de indicadores que podem ser implementados:

- Quantidade de requisições criadas.
- Quantidade de bolsas alocadas.
- Tempo de planejamento de rotas.
- Quantidade de bolsas disponíveis no estoque.
- Quantidade de veículos ativos no transporte.

Os nomes abaixo são referências de nomenclatura, não uma declaração de que todas essas métricas já estejam implementadas:

```text
rotavital_requisicoes_criadas_total
rotavital_bolsas_alocadas_total
rotavital_rota_planejamento_seconds_*
rotavital_estoque_bolsas_disponiveis
rotavital_transporte_veiculos_ativos
```

Somente devem ser documentadas como métricas implementadas aquelas que estiverem disponíveis no endpoint Actuator e forem consultáveis no Prometheus.

---

## 6. Dashboards no Grafana

O Grafana centraliza a visualização das métricas e a exploração dos dados coletados.

Acesso local:

http://localhost:3000

As credenciais iniciais são definidas pelas variáveis:

```env
GRAFANA_ADMIN_USER
GRAFANA_ADMIN_PASSWORD
```

Os dashboards versionados estão localizados em:

```text
grafana/dashboards/
```

Os arquivos JSON previstos são:

```text
rota-vital-aplicacao.json
rota-vital-infraestrutura.json
```

### 6.1 Dashboard Rota Vital — Aplicação

Destinado ao acompanhamento dos indicadores da aplicação.

Permite visualizar métricas relacionadas a:

- Requisições HTTP.
- Desempenho da aplicação.
- Memória da JVM.
- Threads.
- Tempo de atividade.
- Indicadores de processamento disponíveis.

### 6.2 Dashboard Rota Vital — Infraestrutura

Destinado ao acompanhamento dos recursos utilizados pelo ambiente.

Permite visualizar indicadores relacionados a:

- CPU do ambiente monitorado.
- Memória.
- Uso de disco e filesystem, quando disponíveis.
- Consumo de CPU dos contêineres.
- Consumo de memória dos contêineres.

Os dashboards são provisionados a partir dos arquivos JSON e das configurações existentes em `grafana/provisioning/`.

Após alterações nos arquivos de provisionamento, verifique os logs do Grafana e confirme se os dashboards e datasources foram carregados corretamente.

---

## 7. Centralização de logs com Alloy e Loki

A coleta de logs é realizada pelo Grafana Alloy, que utiliza o Docker socket para descobrir e acompanhar os contêineres.

O arquivo de configuração é:

```text
alloy/config.alloy
```

O Alloy identifica os contêineres, aplica rótulos e encaminha os registros ao Loki por meio do endpoint:

```text
http://loki:3100/loki/api/v1/push
```

O Loki armazena e disponibiliza os registros para consulta pelo Grafana.

### 7.1 Consulta de logs no Grafana

Acesse:

http://localhost:3000

Depois:

1. Abra **Explore**.
2. Selecione o datasource Loki.
3. Escolha o modo de consulta Code.
4. Execute uma consulta LogQL.

Consulta dos logs da aplicação:

```logql
{application="tuguy"}
```

Consulta por contêiner:

```logql
{container="rota-vital-app"}
```

Consulta de mensagens relacionadas ao Hibernate:

```logql
{container="rota-vital-app"} |= "Hibernate:"
```

Os resultados dependem da execução da aplicação e da chegada dos registros ao Loki.

---

## 8. Rastreamento distribuído com Tempo

O Grafana Tempo é utilizado como backend de armazenamento e consulta de traces.

O arquivo de configuração é:

```text
tempo/tempo.yml
```

O serviço possui os seguintes receptores:

| Protocolo | Porta | Finalidade |
|---|---:|---|
| OTLP gRPC | 4317 | Receber traces por gRPC |
| OTLP HTTP | 4318 | Receber traces por HTTP |
| HTTP API | 3200 | Consultar e disponibilizar a API do Tempo |

A aplicação Spring Boot possui configuração de exportação OTLP HTTP:

```properties
management.opentelemetry.tracing.export.otlp.endpoint=http://tempo:4318/v1/traces
management.tracing.sampling.probability=1.0
```

A amostragem de 100% é utilizada durante a validação para facilitar a observação das requisições. Em ambientes de maior volume, essa taxa deve ser reavaliada.

### 8.1 Separação entre métricas e traces

As métricas da aplicação continuam sendo coletadas pelo Prometheus por meio de:

```text
http://app:8080/actuator/prometheus
```

O envio de traces ocorre separadamente, pelo endpoint OTLP HTTP do Tempo:

```text
http://tempo:4318/v1/traces
```

A configuração atual desativa a exportação OTLP de métricas:

```properties
management.otlp.metrics.export.enabled=false
```

Isso evita que um exportador de métricas não utilizado tente enviar dados para um endpoint OTLP, mantendo a coleta de métricas pelo Prometheus.

### 8.2 Consulta de traces

No Grafana:

1. Acesse **Connections → Data sources**.
2. Confirme a existência do datasource Tempo.
3. Verifique se a URL está configurada como `http://tempo:3200`.
4. Utilize **Save & test** para validar a conexão.
5. Abra **Explore**.
6. Selecione Tempo.
7. Consulte os traces disponíveis.

A validação deve utilizar requisições reais da aplicação e identificar rastreamentos com spans correspondentes às operações efetivamente instrumentadas.

### 8.3 Correlação entre logs e traces

A correlação entre Loki e Tempo depende da presença do identificador `traceId` nos logs da aplicação.

Quando a instrumentação disponibilizar os identificadores no contexto de logging, os registros poderão apresentar informações como:

```text
traceId=<identificador-do-trace>
spanId=<identificador-do-span>
```

O datasource Loki pode utilizar campos derivados para extrair o `traceId` e criar um link para o datasource Tempo.

Para considerar a integração concluída, devem ser verificadas as seguintes condições:

- A aplicação exporta traces reais para o Tempo.
- O trace apresenta os spans correspondentes à requisição.
- Os logs da aplicação apresentam `traceId` e `spanId`.
- O `traceId` do log corresponde ao identificador do trace no Tempo.
- O link disponibilizado no Loki abre o rastreamento correspondente.

A existência do contêiner Tempo ou de seus logs de inicialização não comprova, isoladamente, o recebimento de traces da aplicação.

**Situação da integração:** registrar como concluída somente após a validação de ponta a ponta e a inclusão das evidências no relatório técnico.

---

## 9. Acesso remoto ao Grafana

A interface local do Grafana está disponível em:

```text
http://localhost:3000
```

O acesso remoto deve ser configurado por meio de uma solução apropriada, como:

- VM em nuvem.
- Cloudflare Tunnel.
- ngrok.
- VPN institucional ou rede privada.

A URL pública deve ser registrada somente após a configuração e o teste de acesso externo.

### 9.1 Usuário para avaliação

Deve ser criada uma conta específica para o professor, com papel:

```text
Viewer
```

Essa conta permite visualizar os dashboards sem conceder privilégios administrativos.

### 9.2 Cuidados com exposição

Somente o Grafana deve ser disponibilizado externamente.

Não devem ser expostos publicamente:

- Prometheus.
- Loki.
- Tempo.
- Node Exporter.
- cAdvisor.
- Endpoint Actuator.
- Interfaces administrativas internas.

A URL remota, o usuário de avaliação e o período de disponibilidade devem ser preenchidos no relatório após a configuração efetiva.

**Situação do acesso remoto:** informar como pendente enquanto não houver uma URL HTTPS funcional e testada externamente.

---

## 10. Segurança e persistência de dados

### 10.1 Variáveis de ambiente

- Manter `.env` fora do versionamento.
- Manter `.env.example` disponível como modelo.
- Não publicar senhas, tokens ou credenciais reais no README.
- Não compartilhar a conta administrativa do Grafana.
- Utilizar um usuário Viewer para avaliação.

### 10.2 Volumes persistentes

O Docker Compose utiliza volumes nomeados para preservar os dados de:

- Prometheus.
- Grafana.
- Loki.
- Tempo.
- Alloy.

A aplicação também utiliza o diretório local:

```text
./data
```

Esse diretório é montado no contêiner da aplicação em:

```text
/app/data
```

Os dados devem ser preservados durante reinicializações e atualizações do ambiente.

**Atenção:** não execute comandos que removam volumes ou apaguem o diretório `data` sem verificar previamente o conteúdo e a necessidade de backup.

### 10.3 Arquivos que devem permanecer versionados

```text
docker-compose.yml
.env.example

prometheus/
  prometheus.yml

grafana/
  provisioning/
  dashboards/

loki/
  loki-config.yml

tempo/
  tempo.yml

alloy/
  config.alloy

README_observabilidade_Rota_Vital.md
```

Não versionar `.env`, senhas reais, arquivos de banco de dados locais ou dados privados.

---

## 11. Procedimento de validação antes da entrega

Antes de considerar a infraestrutura operacional, execute as verificações abaixo:

| Etapa | Validação | Resultado esperado |
|---|---|---|
| 1 | `docker compose ps` | Todos os serviços em execução |
| 2 | `/actuator/health` | Aplicação respondendo |
| 3 | `/actuator/prometheus` | Métricas disponíveis |
| 4 | Prometheus → Status → Targets | Jobs `hemo-flash`, `node-exporter` e `cadvisor` em estado UP |
| 5 | Grafana → Datasources | Prometheus, Loki e Tempo provisionados e acessíveis |
| 6 | Dashboard de aplicação | Indicadores com dados |
| 7 | Dashboard de infraestrutura | Indicadores com dados |
| 8 | Grafana Explore → Loki | Logs reais da aplicação disponíveis |
| 9 | Grafana Explore → Tempo | Traces reais disponíveis |
| 10 | Correlação Loki → Tempo | Mesmo `traceId` no log e no trace |
| 11 | Acesso remoto | URL HTTPS funcional e conta Viewer testada |
| 12 | GitHub | Configurações e documentação versionadas sem segredos |

### Comandos rápidos de verificação

```powershell
docker compose ps

Invoke-WebRequest `
  -Uri "http://localhost:8080/actuator/health" `
  -UseBasicParsing

Invoke-WebRequest `
  -Uri "http://localhost:8080/actuator/prometheus" `
  -UseBasicParsing

Invoke-WebRequest `
  -Uri "http://localhost:9090/-/ready" `
  -UseBasicParsing

Invoke-WebRequest `
  -Uri "http://localhost:3000/api/health" `
  -UseBasicParsing
```

A validação de Loki e Tempo deve ser realizada também por meio das consultas no Grafana, verificando a chegada efetiva dos registros e rastreamentos.

---

## 12. Estrutura dos arquivos de observabilidade

```text
HemoFlash-Rota-Vital/
│
├── back-end/
│   └── src/main/resources/
│       └── application.properties
│
├── prometheus/
│   └── prometheus.yml
│
├── grafana/
│   ├── provisioning/
│   │   └── datasources/
│   │       └── datasources.yml
│   └── dashboards/
│       ├── rota-vital-aplicacao.json
│       └── rota-vital-infraestrutura.json
│
├── loki/
│   └── loki-config.yml
│
├── tempo/
│   └── tempo.yml
│
├── alloy/
│   └── config.alloy
│
├── docker-compose.yml
├── .env.example
└── README_observabilidade_Rota_Vital.md
```

---

## 13. Considerações finais

A infraestrutura de observabilidade do HemoFlash — Rota Vital foi organizada para integrar monitoramento de aplicação, monitoramento de infraestrutura, centralização de logs e rastreamento distribuído.

A combinação de Prometheus, Grafana, Node Exporter, cAdvisor, Alloy, Loki e Tempo permite estruturar uma visão centralizada do comportamento dos serviços, apoiando a identificação de falhas, a análise de desempenho e a manutenção do ambiente.

A documentação deve acompanhar a configuração efetivamente versionada no repositório. Funcionalidades como métricas de negócio, correlação entre logs e traces e acesso remoto devem ser apresentadas como concluídas somente após seus respectivos testes e validações.

**Projeto:** HemoFlash — Rota Vital  
**Repositório:** https://github.com/HemoFlash/HemoFlash-Rota-Vital  
**Documento:** README de Observabilidade