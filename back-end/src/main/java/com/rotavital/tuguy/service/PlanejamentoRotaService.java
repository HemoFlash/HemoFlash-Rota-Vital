package com.rotavital.tuguy.service;

import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rotavital.tuguy.model.PlanejamentoRota;
import com.rotavital.tuguy.model.bolsahemocomponente;
import com.rotavital.tuguy.model.hospital;
import com.rotavital.tuguy.model.requisicao;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Service
public class PlanejamentoRotaService {

    private static final String REFRIGERADO = "REFRIGERADO";
    private static final String NAO_REFRIGERADO = "NAO_REFRIGERADO";
    private static final int VELOCIDADE_REFRIGERADO_KMH = 50;
    private static final int VELOCIDADE_NAO_REFRIGERADO_KMH = 70;

    private final bolsahemocomponenteservice bolsaService;
    private final hospitalservice hospitalService;
    private final RoteamentoVizinhoMaisProximoService vizinhoMaisProximoService;
    private final Timer tempoPlanejamentoRota;

    public PlanejamentoRotaService(
            bolsahemocomponenteservice bolsaService,
            hospitalservice hospitalService,
            RoteamentoVizinhoMaisProximoService vizinhoMaisProximoService,
            MeterRegistry registry) {
        this.bolsaService = bolsaService;
        this.hospitalService = hospitalService;
        this.vizinhoMaisProximoService = vizinhoMaisProximoService;
        this.tempoPlanejamentoRota = Timer.builder("rotavital.planejamento.rota")
                .description("Tempo gasto na execucao do planejamento de rotas")
                .register(registry);
    }
  

    @Transactional(readOnly = true)
public PlanejamentoRota planejar(requisicao requisicao, String modalidade) {
    return tempoPlanejamentoRota.record(() -> planejarInterno(requisicao, modalidade));
}

private PlanejamentoRota planejarInterno(requisicao requisicao, String modalidade) {

        String transporte = normalizarModalidade(modalidade);
        List<bolsahemocomponente> bolsas = bolsaService.listarAlocadasPorRequisicao(requisicao.getId());
        if (bolsas.isEmpty()) {
            return resultado("SEM_BOLSA", "Nenhuma bolsa está alocada a esta requisição.",
                    null, null, transporte, List.of(), 0, null, null, null, null);
        }

        String codigoDestino = requisicao.getHospitalDestino();
        hospital destino = codigoDestino == null || codigoDestino.isBlank()
                ? null
                : hospitalService.consultarPorCodigo(codigoDestino).orElse(null);
        if (destino == null) {
            return resultado("SEM_DESTINO", "O hospital de destino não está cadastrado.",
                    null, requisicao.getHospitalDestino(), transporte, List.of(), 0, null, null, null, null);
        }

        bolsahemocomponente bolsa = bolsas.get(0);
        hospital origem = bolsa.getHospitalEstoque();
        if (origem == null) {
            return resultado("SEM_ORIGEM",
                    "A bolsa não possui hospital de estoque informado. Atualize o cadastro da bolsa.",
                    null, destino.getNome(), transporte, List.of(), 0, null, null, null,
                    limiteValidade(bolsa.getDataValidade()));
        }

        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime validade = limiteValidade(bolsa.getDataValidade());
        if (validade == null || !agora.isBefore(validade)) {
            return resultado("HEMOCOMPONENTE_VENCIDO",
                    "O hemocomponente já está vencido e não pode ser transportado.",
                    origem.getNome(), destino.getNome(), transporte, List.of(), 0, null, null, null, validade);
        }

        Duration tolerancia = toleranciaTransporte(bolsa.getComponente(), transporte);
        if (tolerancia == null) {
            return resultado("COMPONENTE_NAO_SUPORTADO",
                    "Não há limite de transporte demonstrativo configurado para este componente.",
                    origem.getNome(), destino.getNome(), transporte, List.of(), 0, null, null, null, validade);
        }

        Map<String, List<RoteamentoVizinhoMaisProximoService.Trecho>> grafo = criarGrafo();
        RoteamentoVizinhoMaisProximoService.Resultado caminhoVizinho =
                vizinhoMaisProximoService.calcular(origem.getCodigo(), destino.getCodigo(), grafo);
        Caminho caminho = buscarCaminho(origem.getCodigo(), destino.getCodigo(), grafo);
        if (caminho == null) {
            return resultado("SEM_ROTA",
                    "Não foi encontrada rota cadastrada entre os hospitais com os dados sintéticos disponíveis.",
                    origem.getNome(), destino.getNome(), transporte, List.of(), 0, null, tolerancia, null, validade);
        }
        List<String> caminhoVizinhoNomes = caminhoVizinho == null
                ? List.of() : nomesHospitais(caminhoVizinho.caminho());

        int velocidade = REFRIGERADO.equals(transporte)
                ? VELOCIDADE_REFRIGERADO_KMH : VELOCIDADE_NAO_REFRIGERADO_KMH;
        long minutos = (long) Math.ceil(caminho.distanciaKm() * 60 / velocidade);
        Duration duracao = Duration.ofMinutes(minutos);
        LocalDateTime chegada = agora.plus(duracao);
        if (duracao.compareTo(tolerancia) > 0) {
            return resultadoComComparacao("TEMPO_TRANSPORTE_EXCEDIDO",
                    "A duração estimada supera o tempo sintético permitido para este componente e transporte.",
                    origem.getNome(), destino.getNome(), transporte, caminho.hospitais(),
                    caminho.distanciaKm(), caminhoVizinhoNomes,
                    caminhoVizinho == null ? 0.0 : caminhoVizinho.distanciaKm(),
                    duracao, tolerancia, chegada, validade);
        }
        if (chegada.isAfter(validade)) {
            return resultadoComComparacao("VENCIMENTO_NO_TRAJETO",
                    "O hemocomponente venceria antes da chegada ao hospital de destino.",
                    origem.getNome(), destino.getNome(), transporte, caminho.hospitais(),
                    caminho.distanciaKm(), caminhoVizinhoNomes,
                    caminhoVizinho == null ? 0.0 : caminhoVizinho.distanciaKm(),
                    duracao, tolerancia, chegada, validade);
        }

        return resultadoComComparacao("ROTA_ENCONTRADA",
                "Rota encontrada. A duração respeita o limite de transporte e a data de validade.",
                origem.getNome(), destino.getNome(), transporte, caminho.hospitais(),
                caminho.distanciaKm(), caminhoVizinhoNomes,
                caminhoVizinho == null ? 0.0 : caminhoVizinho.distanciaKm(),
                duracao, tolerancia, chegada, validade);
    }

    private Caminho buscarCaminho(String origem, String destino,
                                  Map<String, List<RoteamentoVizinhoMaisProximoService.Trecho>> grafo) {
        if (origem.equals(destino)) {
            hospital atual = hospitalService.consultarPorCodigo(origem).orElseThrow();
            return new Caminho(List.of(atual.getNome()), 0);
        }

        Map<String, Double> distancias = new HashMap<>();
        Map<String, String> anteriores = new HashMap<>();
        PriorityQueue<No> fila = new PriorityQueue<>(Comparator.comparingDouble(No::distanciaKm));
        distancias.put(origem, 0.0);
        fila.add(new No(origem, 0));

        while (!fila.isEmpty()) {
            No atual = fila.poll();
            if (atual.distanciaKm() > distancias.getOrDefault(atual.codigo(), Double.POSITIVE_INFINITY)) {
                continue;
            }
            if (atual.codigo().equals(destino)) {
                break;
            }
            for (RoteamentoVizinhoMaisProximoService.Trecho trecho
                    : grafo.getOrDefault(atual.codigo(), List.of())) {
                double total = atual.distanciaKm() + trecho.distanciaKm();
                if (total < distancias.getOrDefault(trecho.destino(), Double.POSITIVE_INFINITY)) {
                    distancias.put(trecho.destino(), total);
                    anteriores.put(trecho.destino(), atual.codigo());
                    fila.add(new No(trecho.destino(), total));
                }
            }
        }

        Double distancia = distancias.get(destino);
        if (distancia == null) {
            return null;
        }

        List<String> codigos = new ArrayList<>();
        for (String local = destino; local != null; local = anteriores.get(local)) {
            codigos.add(local);
        }
        Collections.reverse(codigos);
        List<String> hospitais = codigos.stream()
                .map(codigo -> hospitalService.consultarPorCodigo(codigo)
                        .map(hospital::getNome)
                        .orElse(codigo))
                .toList();
        return new Caminho(hospitais, distancia);
    }

    private Map<String, List<RoteamentoVizinhoMaisProximoService.Trecho>> criarGrafo() {
        Map<String, List<RoteamentoVizinhoMaisProximoService.Trecho>> grafo = new HashMap<>();
        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco", "Hospital da Restauração (HR)", 1.4);
        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco", "Hospital Santa Joana Recife", 2.1);
        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco", "Hospital Esperança Recife", 1.2);
        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco",
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", 1.6);
        adicionarTrechoEntreHospitais(grafo,
                "Hospital da Restauração (HR)", "Hospital Santa Joana Recife", 1.2);
        adicionarTrechoEntreHospitais(grafo,
                "Hospital da Restauração (HR)", "Hospital Esperança Recife", 1.8);
        adicionarTrechoEntreHospitais(grafo,
                "Hospital da Restauração (HR)",
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", 2.2);
        adicionarTrechoEntreHospitais(grafo,
                "Hospital Santa Joana Recife", "Hospital Esperança Recife", 2.4);
        adicionarTrechoEntreHospitais(grafo,
                "Hospital Santa Joana Recife",
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", 2.8);
        adicionarTrechoEntreHospitais(grafo,
                "Hospital Esperança Recife",
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", 1.1);

        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco", "Hospital Olinda", 18);
        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco", "Hospital Caruaru", 135);
        adicionarTrechoEntreHospitais(grafo,
                "Real Hospital Português de Beneficência em Pernambuco", "Hospital Petrolina", 730);
        adicionarTrechoEntreHospitais(grafo, "Hospital da Restauração (HR)", "Hospital Olinda", 17);
        adicionarTrechoEntreHospitais(grafo, "Hospital da Restauração (HR)", "Hospital Caruaru", 137);
        adicionarTrechoEntreHospitais(grafo, "Hospital da Restauração (HR)", "Hospital Petrolina", 735);
        adicionarTrechoEntreHospitais(grafo, "Hospital Santa Joana Recife", "Hospital Olinda", 19);
        adicionarTrechoEntreHospitais(grafo, "Hospital Santa Joana Recife", "Hospital Caruaru", 138);
        adicionarTrechoEntreHospitais(grafo, "Hospital Santa Joana Recife", "Hospital Petrolina", 738);
        adicionarTrechoEntreHospitais(grafo, "Hospital Esperança Recife", "Hospital Olinda", 18.5);
        adicionarTrechoEntreHospitais(grafo, "Hospital Esperança Recife", "Hospital Caruaru", 136);
        adicionarTrechoEntreHospitais(grafo, "Hospital Esperança Recife", "Hospital Petrolina", 732);
        adicionarTrechoEntreHospitais(grafo,
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", "Hospital Olinda", 20);
        adicionarTrechoEntreHospitais(grafo,
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", "Hospital Caruaru", 140);
        adicionarTrechoEntreHospitais(grafo,
                "IMIP - Instituto de Medicina Integral Professor Fernando Figueira", "Hospital Petrolina", 740);
        adicionarTrechoBidirecional(grafo, "OLI0001", "CAR0001", 145);
        adicionarTrechoBidirecional(grafo, "CAR0001", "PET0001", 590);
        return grafo;
    }

    private void adicionarTrechoEntreHospitais(
                                                Map<String, List<RoteamentoVizinhoMaisProximoService.Trecho>> grafo,
                                                String nomeOrigem, String nomeDestino, double distanciaKm) {
        hospital origem = hospitalService.consultarPorNome(nomeOrigem).orElse(null);
        hospital destino = hospitalService.consultarPorNome(nomeDestino).orElse(null);
        if (origem != null && destino != null) {
            adicionarTrechoBidirecional(grafo, origem.getCodigo(), destino.getCodigo(), distanciaKm);
        }
    }

    private void adicionarTrechoBidirecional(
                                             Map<String, List<RoteamentoVizinhoMaisProximoService.Trecho>> grafo,
                                             String origem, String destino, double distanciaKm) {
        if (hospitalService.existePorCodigo(origem)
                && hospitalService.existePorCodigo(destino)) {
            grafo.computeIfAbsent(origem, chave -> new ArrayList<>())
                    .add(new RoteamentoVizinhoMaisProximoService.Trecho(destino, distanciaKm));
            grafo.computeIfAbsent(destino, chave -> new ArrayList<>())
                    .add(new RoteamentoVizinhoMaisProximoService.Trecho(origem, distanciaKm));
        }
    }

    private Duration toleranciaTransporte(String componente, String modalidade) {
        String normalizado = Normalizer.normalize(componente == null ? "" : componente, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        long horas;
        if (normalizado.contains("hemacia")) {
            horas = REFRIGERADO.equals(modalidade) ? 24 : 2;
        } else if (normalizado.contains("plasma")) {
            horas = REFRIGERADO.equals(modalidade) ? 12 : 1;
        } else if (normalizado.contains("plaqueta")) {
            horas = REFRIGERADO.equals(modalidade) ? 6 : 1;
        } else {
            return null;
        }
        return Duration.ofHours(horas);
    }

    private String normalizarModalidade(String modalidade) {
        if (modalidade == null || modalidade.isBlank() || REFRIGERADO.equalsIgnoreCase(modalidade)) {
            return REFRIGERADO;
        }
        if (NAO_REFRIGERADO.equalsIgnoreCase(modalidade)) {
            return NAO_REFRIGERADO;
        }
        throw new IllegalArgumentException("Modalidade deve ser REFRIGERADO ou NAO_REFRIGERADO.");
    }

    private LocalDateTime limiteValidade(LocalDate validade) {
        return validade == null ? null : validade.atTime(LocalTime.MAX);
    }

    private PlanejamentoRota resultado(String status, String mensagem, String origem, String destino,
                                       String modalidade, List<String> caminho, double distancia,
                                       Duration duracao, Duration tolerancia, LocalDateTime chegada,
                                       LocalDateTime validade) {
        return new PlanejamentoRota(status, mensagem, origem, destino, modalidade, caminho, distancia,
                duracao, tolerancia, chegada, validade);
    }

    private PlanejamentoRota resultadoComComparacao(
            String status, String mensagem, String origem, String destino, String modalidade,
            List<String> caminhoDijkstra, double distanciaDijkstra,
            List<String> caminhoVizinho, double distanciaVizinho,
            Duration duracao, Duration tolerancia, LocalDateTime chegada, LocalDateTime validade) {
        return new PlanejamentoRota(status, mensagem, origem, destino, modalidade,
                caminhoDijkstra, distanciaDijkstra, caminhoVizinho, distanciaVizinho,
                duracao, tolerancia, chegada, validade);
    }

    private List<String> nomesHospitais(List<String> codigos) {
        return codigos.stream()
                .map(codigo -> hospitalService.consultarPorCodigo(codigo)
                        .map(hospital::getNome)
                        .orElse(codigo))
                .toList();
    }

    private record No(String codigo, double distanciaKm) {
    }

    private record Caminho(List<String> hospitais, double distanciaKm) {
    }
}
