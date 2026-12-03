package com.rotavital.tuguy.contextos.alocacao.domain;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record TipoSanguineo(String codigo) {

    private static final Map<String, Set<String>> DOADORES_COMPATIVEIS = Map.of(
            "O-", Set.of("O-"),
            "O+", Set.of("O-", "O+"),
            "A-", Set.of("O-", "A-"),
            "A+", Set.of("O-", "O+", "A-", "A+"),
            "B-", Set.of("O-", "B-"),
            "B+", Set.of("O-", "O+", "B-", "B+"),
            "AB-", Set.of("O-", "A-", "B-", "AB-"),
            "AB+", Set.of("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+")
    );

    public TipoSanguineo {
        if (codigo == null) {
            throw new IllegalArgumentException("Tipo sanguíneo é obrigatório.");
        }
        codigo = codigo.trim().toUpperCase(Locale.ROOT);
        if (!DOADORES_COMPATIVEIS.containsKey(codigo)) {
            throw new IllegalArgumentException("Tipo sanguíneo inválido: " + codigo);
        }
    }

    public boolean recebeDe(TipoSanguineo doador) {
        return doador != null && DOADORES_COMPATIVEIS.get(codigo).contains(doador.codigo);
    }
}
