package com.rotavital.tuguy.contextos.alocacao.domain;

public record Quantidade(int valor) {

    public Quantidade {
        if (valor < 1) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
    }
}
