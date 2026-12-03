package com.rotavital.tuguy.contextos.alocacao.bdd;

import com.rotavital.tuguy.contextos.alocacao.domain.Alocacao;
import com.rotavital.tuguy.contextos.alocacao.domain.BolsaCandidata;
import com.rotavital.tuguy.contextos.alocacao.domain.Componente;
import com.rotavital.tuguy.contextos.alocacao.domain.Quantidade;
import com.rotavital.tuguy.contextos.alocacao.domain.StatusAlocacao;
import com.rotavital.tuguy.contextos.alocacao.domain.TipoSanguineo;
import com.rotavital.tuguy.contextos.alocacao.domain.Validade;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class AlocacaoSteps {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private final AtomicLong ids = new AtomicLong();
    private Alocacao alocacao;
    private List<BolsaCandidata> candidatas;

    @Dado("que a requisição {string} do tipo {string} pede {int} bolsas de {string}")
    public void configurarRequisicao(String id, String tipo, int quantidade, String componente) {
        alocacao = new Alocacao(Long.parseLong(id), new TipoSanguineo(tipo),
                new Componente(componente), new Quantidade(quantidade));
    }

    @Dado("as bolsas candidatas são")
    public void configurarBolsas(DataTable tabela) {
        candidatas = tabela.asMaps().stream()
                .map(this::criarBolsa)
                .toList();
    }

    @Quando("confirmo a alocação na data {string}")
    public void confirmarAlocacao(String data) {
        alocacao.confirmar(candidatas, LocalDate.parse(data));
    }

    @Entao("a quantidade alocada é {int} e o status é {string}")
    public void validarQuantidadeEStatus(int quantidade, String status) {
        assertEquals(quantidade, alocacao.quantidadeAlocada());
        assertEquals(StatusAlocacao.valueOf(status), alocacao.status());
    }

    @Entao("as bolsas alocadas seguem FEFO na ordem {string}")
    public void validarOrdemFefo(String codigos) {
        assertEquals(List.of(codigos.split(",\\s*")),
                alocacao.itens().stream().map(item -> item.codigoBolsa()).toList());
    }

    private BolsaCandidata criarBolsa(Map<String, String> dados) {
        return new BolsaCandidata(
                ids.incrementAndGet(),
                dados.get("codigo"),
                new TipoSanguineo(dados.get("tipo")),
                new Componente(dados.get("componente")),
                new Validade(HOJE.plusDays(Long.parseLong(dados.get("diasAteVencer")))),
                "DISPONIVEL".equals(dados.get("status")),
                null);
    }
}
