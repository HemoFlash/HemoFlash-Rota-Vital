package com.rotavital.tuguy.contextos.alocacao.application;

import com.rotavital.tuguy.contextos.alocacao.domain.Alocacao;
import com.rotavital.tuguy.contextos.alocacao.domain.Componente;
import com.rotavital.tuguy.contextos.alocacao.domain.Quantidade;
import com.rotavital.tuguy.contextos.alocacao.domain.TipoSanguineo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class AlocacaoService {

    private final BolsasAlocacaoPort bolsas;

    public AlocacaoService(BolsasAlocacaoPort bolsas) {
        this.bolsas = bolsas;
    }

    @Transactional
    public Alocacao confirmar(Long requisicaoId, String tipoSanguineo,
                              String componente, int quantidadeSolicitada) {
        Alocacao alocacao = new Alocacao(
                requisicaoId,
                new TipoSanguineo(tipoSanguineo),
                new Componente(componente),
                new Quantidade(quantidadeSolicitada));
        alocacao.confirmar(bolsas.buscarCandidatas(requisicaoId), LocalDate.now());
        bolsas.persistir(alocacao);
        return alocacao;
    }

}
