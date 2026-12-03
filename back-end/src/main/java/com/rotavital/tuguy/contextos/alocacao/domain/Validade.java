package com.rotavital.tuguy.contextos.alocacao.domain;

import java.time.LocalDate;
import java.util.Objects;

public record Validade(LocalDate data) implements Comparable<Validade> {

    public Validade {
        Objects.requireNonNull(data, "Data de validade é obrigatória.");
    }

    public boolean estaVencidaEm(LocalDate hoje) {
        return data.isBefore(Objects.requireNonNull(hoje, "Data de referência é obrigatória."));
    }

    @Override
    public int compareTo(Validade outra) {
        return data.compareTo(Objects.requireNonNull(outra, "Validade para comparação é obrigatória.").data);
    }
}
