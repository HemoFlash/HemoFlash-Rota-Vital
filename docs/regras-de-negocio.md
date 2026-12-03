# Rota Vital — Regras de Negócio (Service Layer)

> Complementa o modelo de domínio e registra as regras aplicadas pela implementação atual.

## RequisicaoService

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN01 | `hospitalDestino`, `tipoSanguineo`, `componente` e `quantidadeSolicitada` são obrigatórios ao registrar requisição; a quantidade deve ser maior que zero | `requisicaocontroller.salvar()` e validação de entrada | Erros de validação associados ao campo | HU02 C2 |
| RN02 | Requisição registrada recebe `id` automático; registros anteriores à quantidade solicitada mantêm o padrão de uma bolsa | `requisicaoservice.salvar()` / migração SQL | — | HU02 C1 |
| RN03 | `tipoSanguineo` deve ser um dos oito tipos ABO/Rh aceitos pelo domínio | `TipoSanguineo` na criação da alocação | `IllegalArgumentException` | HU04 |

## BolsaService / AlocacaoService

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN04 | Bolsa só pode ser alocada se estiver disponível (ou já pertencer à mesma alocação), não estiver vencida e for compatível com tipo e componente solicitados | `Alocacao.confirmar()` | `IllegalStateException` se a quantidade elegível for insuficiente | HU03 C1 |
| RN05 | Selecionar, sem duplicidade, exatamente a quantidade solicitada de bolsas elegíveis, em ordem crescente de validade (FEFO); confirmar todas em uma transação e marcar como `ALOCADA` | `Alocacao.confirmar()` e `BolsaAlocacaoAdapter.persistir()` | A alocação é rejeitada integralmente se uma invariante falhar | HU03 C2 |
| RN06 | Se não houver bolsas compatíveis/disponíveis em quantidade suficiente, não confirmar nenhuma alocação e informar a quantidade encontrada | `AlocacaoService.confirmar()` | `IllegalStateException` com a quantidade solicitada e encontrada | HU03 C3 |
| RN07 | Compatibilidade ABO/Rh entre receptor (requisição) e doador (bolsa) é checada pela matriz fixa; a regra é didática e não clínica | `TipoSanguineo.recebeDe()` | Tipo inválido gera `IllegalArgumentException` | HU04 |

## EstoqueService

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN08 | Consulta por tipo/componente sem unidades deve retornar indicação explícita de indisponibilidade, não erro genérico | `consultarDisponibilidade()` | resposta `disponivel: false` (não exceção) | HU01 C3 |
| RN09 | `quantidadeTotal` deve ser recalculado sempre que uma bolsa mudar de status (nova doação, alocação, descarte) | `atualizarQuantidade()`, chamado em callback de mudança de status da Bolsa | — | HU01, HU07 |

## UsuarioService

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN10 | Cadastro exige e-mail corporativo autorizado e todos os campos obrigatórios preenchidos | `cadastrar()` | `CampoObrigatorioAusenteException` / `EmailNaoAutorizadoException` | HU08 C1, C3 |
| RN11 | Login autentica somente com credenciais corretas; mensagem de erro não deve indicar se o problema é usuário ou senha | `autenticar()` | `CredenciaisInvalidasException` (mensagem genérica) | boa prática — não exigido pela HU, mas recomendável |

## DoacaoService ⚠️ pendente de confirmação

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN12 | Toda Bolsa criada deve referenciar uma Doação de origem; `dataColeta` da Bolsa herda da Doação | `gerarBolsa()` | `DoacaoNaoEncontradaException` | inferida — sem HU explícita, confirmar com o squad antes de implementar |

## DistribuicaoService

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN13 | Cada bolsa deve informar o hospital onde está estocada; o destino vem do hospital da requisição | cadastro da bolsa / planejamento da rota | `HospitalDeEstoqueAusenteException` | HU05 |
| RN14 | A rota é calculada entre hospitais cadastrados usando os trechos da matriz sintética; não existe origem fixa em hemocentro | `PlanejamentoRotaService.buscarCaminho()` | `RotaNaoEncontradaException` | HU05 C1, C4 |
| RN15 | A duração estimada deve respeitar o limite demonstrativo do componente e modalidade, e a chegada não pode ultrapassar o fim do dia indicado em `dataValidade` | `PlanejamentoRotaService.planejar()` | `TransporteInviavelException` / `HemocomponenteVencidoException` | HU05 C2, C3 |

## HospitalService / MonitoramentoTemperaturaService

| ID | Regra | Onde aplicar | Erro sugerido | Origem |
|---|---|---|---|---|
| RN16 | O código do hospital é gerado pelo sistema usando as três primeiras letras do município e uma sequência de quatro dígitos, sem campo editável no cadastro | `hospitalservice.cadastrar()` | Mensagem de validação se não for possível formar o prefixo ou se a sequência acabar | Cadastro de hospitais |
| RN17 | A leitura periódica de temperatura pertence ao veículo registrado em transporte; veículos com transporte concluído não recebem novas leituras nem aparecem entre os ativos | `monitoramentotemperaturaservice.atualizarLeituras()` / `concluirTransporte()` | Veículo não encontrado ao concluir transporte | HU06 |

## Observações de implementação

- Regras de validação de campo (RN01, RN03, RN10) devem ser aplicadas na camada de serviço, **não só no banco** — é item explícito do checklist da rubrica ("regras de validade aplicadas nas operações, não apenas no banco").
- RN04–RN07 concentram a lógica de alocação/compatibilidade: bom candidato a isolar num `AlocacaoService` separado do `BolsaService` de CRUD simples, e a aplicar um padrão de projeto (Strategy para critério de priorização, por exemplo) — atende ao critério "ao menos um padrão de projeto aplicado e justificado".
- Cada exceção sugerida deve ter uma mensagem que aponte exatamente qual regra foi violada, para bater com os cenários de aceitação ("deve informar qual dado precisa ser preenchido").
