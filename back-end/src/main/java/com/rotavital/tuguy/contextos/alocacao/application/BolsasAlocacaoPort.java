package com.rotavital.tuguy.contextos.alocacao.application;

import com.rotavital.tuguy.contextos.alocacao.domain.Alocacao;
import com.rotavital.tuguy.contextos.alocacao.domain.BolsaCandidata;

import java.util.List;

public interface BolsasAlocacaoPort {

    List<BolsaCandidata> buscarCandidatas(Long requisicaoId);

    void persistir(Alocacao alocacao);
}
