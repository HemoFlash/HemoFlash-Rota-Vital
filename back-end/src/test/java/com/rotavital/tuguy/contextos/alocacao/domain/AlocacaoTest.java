package com.rotavital.tuguy.contextos.alocacao.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlocacaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

    @Test
    void confirmarSelecionaSomenteAQuantidadeSolicitadaEmOrdemFefo() {
        Alocacao alocacao = novaAlocacao(2);
        List<BolsaCandidata> candidatas = List.of(
                bolsa(1, "FEFO-30", "O+", "Hemácias", 30, true, null),
                bolsa(2, "FEFO-10", "O+", "Hemácias", 10, true, null),
                bolsa(3, "FEFO-20", "A-", "Hemácias", 20, true, null));

        alocacao.confirmar(candidatas, HOJE);

        assertEquals(List.of("FEFO-10", "FEFO-20"),
                alocacao.itens().stream().map(ItemAlocado::codigoBolsa).toList());
        assertEquals(2, alocacao.quantidadeAlocada());
        assertEquals(StatusAlocacao.CONFIRMADA, alocacao.status());
        assertTrue(alocacao.itens().stream()
                .allMatch(item -> item.quantidade().valor() == 1
                        && item.status() == StatusAlocacao.CONFIRMADA));
    }

    @Test
    void confirmarIgnoraBolsasIndisponiveisVencidasIncompativeisOuDeOutroComponente() {
        Alocacao alocacao = novaAlocacao(1);
        List<BolsaCandidata> candidatas = List.of(
                bolsa(1, "INDISPONIVEL", "O+", "Hemácias", 1, false, 99L),
                bolsa(2, "VENCIDA", "O+", "Hemácias", -1, true, null),
                bolsa(3, "TIPO-INCORRETO", "B-", "Hemácias", 1, true, null),
                bolsa(4, "COMPONENTE-INCORRETO", "O+", "Plasma", 1, true, null),
                bolsa(5, "VALIDA", "O+", "Hemácias", 5, true, null));

        alocacao.confirmar(candidatas, HOJE);

        assertEquals(List.of("VALIDA"),
                alocacao.itens().stream().map(ItemAlocado::codigoBolsa).toList());
    }

    @Test
    void confirmarFalhaSemAlterarOAgregadoQuandoEstoqueNaoAtendeQuantidade() {
        Alocacao alocacao = novaAlocacao(2);

        assertThrows(IllegalStateException.class,
                () -> alocacao.confirmar(
                        List.of(bolsa(1, "UNICA", "O+", "Hemácias", 5, true, null)), HOJE));

        assertEquals(StatusAlocacao.PENDENTE, alocacao.status());
        assertTrue(alocacao.itens().isEmpty());
    }

    @Test
    void confirmarRejeitaBolsasDuplicadasEReconfirmacao() {
        Alocacao alocacao = novaAlocacao(1);
        BolsaCandidata bolsa = bolsa(1, "REPETIDA", "O+", "Hemácias", 5, true, null);

        assertThrows(IllegalArgumentException.class,
                () -> alocacao.confirmar(List.of(bolsa, bolsa), HOJE));

        alocacao.confirmar(List.of(bolsa), HOJE);
        assertThrows(IllegalStateException.class, () -> alocacao.confirmar(List.of(bolsa), HOJE));
    }

    @Test
    void objetosDeValorValidamENormalizamSeusDados() {
        assertEquals("A+", new TipoSanguineo(" a+ ").codigo());
        assertEquals("hemácias", new Componente(" Hemácias ").nome());
        assertThrows(IllegalArgumentException.class, () -> new TipoSanguineo("X+"));
        assertThrows(IllegalArgumentException.class, () -> new Componente(" "));
        assertThrows(IllegalArgumentException.class, () -> new Quantidade(0));
        assertThrows(NullPointerException.class, () -> new Validade(null));
    }

    private Alocacao novaAlocacao(int quantidade) {
        return new Alocacao(10L, new TipoSanguineo("A+"),
                new Componente("Hemácias"), new Quantidade(quantidade));
    }

    private BolsaCandidata bolsa(long id, String codigo, String tipo, String componente,
                                 int dias, boolean disponivel, Long requisicaoId) {
        return new BolsaCandidata(id, codigo, new TipoSanguineo(tipo),
                new Componente(componente), new Validade(HOJE.plusDays(dias)),
                disponivel, requisicaoId);
    }
}
