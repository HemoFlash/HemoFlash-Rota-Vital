package com.rotavital.tuguy.contextos.alocacao.domain;

import java.util.Locale;

public record Componente(String nome) {

    public Componente {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Componente é obrigatório.");
        }
        nome = nome.trim().toLowerCase(Locale.ROOT);
    }
}
