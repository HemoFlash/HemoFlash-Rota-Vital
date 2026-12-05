package com.rotavital.tuguy.service;

import com.rotavital.tuguy.model.bolsahemocomponente;
import com.rotavital.tuguy.model.requisicao;
import com.rotavital.tuguy.repository.bolsahemocomponenterepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListarParaAlocacaoTest {

    @Test
    void filtraBolsasDisponiveisPorCompatibilidadeEComponenteEOrdenaPorValidade() {
        var repository = mock(bolsahemocomponenterepository.class);
        var service = new bolsahemocomponenteservice(repository,
                new CompatibilidadeABOService(),
                new bolsahemocomponentefefoservice(),
                new EspalhamentoHash());
        var proxima = bolsa("PROXIMA", "O-", 1, "Hemácias", "DISPONIVEL", null);
        var posterior = bolsa("POSTERIOR", "A+", 3, "HEMACIAS", "DISPONIVEL", null);
        var alocada = bolsa("ALOCADA", "O-", 1, "Hemácias", "ALOCADA", 50L);
        var incompativel = bolsa("INCOMPATIVEL", "B-", 1, "Hemácias", "DISPONIVEL", null);
        var outroComponente = bolsa("OUTRO-COMPONENTE", "O-", 1, "Plasma", "DISPONIVEL", null);
        var vencida = bolsa("VENCIDA", "O-", -1, "Hemácias", "DISPONIVEL", null);
        when(repository.findAll()).thenReturn(
                List.of(posterior, alocada, incompativel, outroComponente, vencida, proxima));

        assertEquals(List.of(proxima, posterior),
                service.listarParaAlocacao(50L, "A+", "HEMÁCIAS"));
    }

    private bolsahemocomponente bolsa(String codigo, String tipoSanguineo, int validadeDias,
                                      String componente, String status, Long requisicaoId) {
        bolsahemocomponente bolsa = new bolsahemocomponente(null, codigo, tipoSanguineo, componente,
                250, LocalDate.now().minusDays(1), LocalDate.now().plusDays(validadeDias),
                status, null);
        bolsa.setId((long) codigo.hashCode());
        if (requisicaoId != null) {
            requisicao requisicao = new requisicao();
            requisicao.setId(requisicaoId);
            bolsa.setRequisicao(requisicao);
        }
        return bolsa;
    }
}
