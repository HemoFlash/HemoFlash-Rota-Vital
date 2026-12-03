package com.rotavital.tuguy.service;

import com.rotavital.tuguy.contextos.alocacao.domain.TipoSanguineo;
import org.springframework.stereotype.Service;

@Service
public class CompatibilidadeABOService {

    public boolean testeABO(String tipoRequisicao, String tipoBolsa) {
        try {
            return new TipoSanguineo(tipoRequisicao).recebeDe(new TipoSanguineo(tipoBolsa));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
