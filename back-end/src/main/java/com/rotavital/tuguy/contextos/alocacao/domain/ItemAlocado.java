package com.rotavital.tuguy.contextos.alocacao.domain;

import java.util.Objects;

public record ItemAlocado(
        Long bolsaId,
        String codigoBolsa,
        TipoSanguineo tipoSanguineo,
        Componente componente,
        Validade validade,
        Quantidade quantidade,
        StatusAlocacao status) {

    public ItemAlocado {
        if (bolsaId == null || bolsaId < 1) {
            throw new IllegalArgumentException("Identificador da bolsa alocada é obrigatório.");
        }
        if (codigoBolsa == null || codigoBolsa.isBlank()) {
            throw new IllegalArgumentException("Código da bolsa alocada é obrigatório.");
        }
        codigoBolsa = codigoBolsa.trim();
        Objects.requireNonNull(tipoSanguineo, "Tipo sanguíneo é obrigatório.");
        Objects.requireNonNull(componente, "Componente é obrigatório.");
        Objects.requireNonNull(validade, "Validade é obrigatória.");
        Objects.requireNonNull(quantidade, "Quantidade é obrigatória.");
        Objects.requireNonNull(status, "Status da alocação é obrigatório.");
    }

    static ItemAlocado confirmar(BolsaCandidata bolsa) {
        return new ItemAlocado(
                bolsa.id(),
                bolsa.codigo(),
                bolsa.tipoSanguineo(),
                bolsa.componente(),
                bolsa.validade(),
                new Quantidade(1),
                StatusAlocacao.CONFIRMADA);
    }
}
