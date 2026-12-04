package com.rotavital.tuguy.contextos.alocacao.domain;

import java.util.Objects;

public record BolsaCandidata(
        Long id,
        String codigo,
        TipoSanguineo tipoSanguineo,
        Componente componente,
        Validade validade,
        boolean disponivel,
        Long requisicaoAssociadaId) {

    public BolsaCandidata {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("Identificador da bolsa é obrigatório.");
        }
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Código da bolsa é obrigatório.");
        }
        codigo = codigo.trim();
        Objects.requireNonNull(tipoSanguineo, "Tipo sanguíneo da bolsa é obrigatório.");
        Objects.requireNonNull(componente, "Componente da bolsa é obrigatório.");
        Objects.requireNonNull(validade, "Validade da bolsa é obrigatória.");
    }

    public boolean podeSerUsadaPor(Long requisicaoId) {
        return disponivel || Objects.equals(requisicaoAssociadaId, requisicaoId);
    }
}
