package com.rotavital.tuguy.contextos.alocacao.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class Alocacao {

    private final Long requisicaoId;
    private final TipoSanguineo tipoSanguineo;
    private final Componente componente;
    private final Quantidade quantidadeSolicitada;
    private List<ItemAlocado> itens = List.of();
    private StatusAlocacao status = StatusAlocacao.PENDENTE;

    public Alocacao(Long requisicaoId, TipoSanguineo tipoSanguineo,
                    Componente componente, Quantidade quantidadeSolicitada) {
        if (requisicaoId == null || requisicaoId < 1) {
            throw new IllegalArgumentException("Identificador da requisição é obrigatório.");
        }
        this.requisicaoId = requisicaoId;
        this.tipoSanguineo = Objects.requireNonNull(tipoSanguineo, "Tipo sanguíneo solicitado é obrigatório.");
        this.componente = Objects.requireNonNull(componente, "Componente solicitado é obrigatório.");
        this.quantidadeSolicitada = Objects.requireNonNull(quantidadeSolicitada, "Quantidade solicitada é obrigatória.");
    }

    public void confirmar(List<BolsaCandidata> candidatas, LocalDate hoje) {
        if (status != StatusAlocacao.PENDENTE) {
            throw new IllegalStateException("Somente uma alocação pendente pode ser confirmada.");
        }
        Objects.requireNonNull(candidatas, "A lista de bolsas candidatas é obrigatória.");
        Objects.requireNonNull(hoje, "A data de referência é obrigatória.");

        Set<Long> idsEncontrados = new HashSet<>();
        List<BolsaCandidata> elegiveis = new ArrayList<>();
        for (BolsaCandidata bolsa : candidatas) {
            Objects.requireNonNull(bolsa, "A lista não pode conter bolsas nulas.");
            if (!idsEncontrados.add(bolsa.id())) {
                throw new IllegalArgumentException("A lista contém uma bolsa repetida: " + bolsa.codigo());
            }
            if (elegivel(bolsa, hoje)) {
                elegiveis.add(bolsa);
            }
        }

        elegiveis.sort(Comparator.comparing(BolsaCandidata::validade)
                .thenComparing(BolsaCandidata::codigo, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(BolsaCandidata::id));

        if (elegiveis.size() < quantidadeSolicitada.valor()) {
            throw new IllegalStateException(
                    "Quantidade insuficiente de bolsas compatíveis e disponíveis: solicitadas "
                            + quantidadeSolicitada.valor() + ", encontradas " + elegiveis.size() + ".");
        }

        itens = elegiveis.stream()
                .limit(quantidadeSolicitada.valor())
                .map(ItemAlocado::confirmar)
                .toList();
        status = StatusAlocacao.CONFIRMADA;
    }

    private boolean elegivel(BolsaCandidata bolsa, LocalDate hoje) {
        return bolsa.podeSerUsadaPor(requisicaoId)
                && !bolsa.validade().estaVencidaEm(hoje)
                && tipoSanguineo.recebeDe(bolsa.tipoSanguineo())
                && componente.equals(bolsa.componente());
    }

    public Long requisicaoId() {
        return requisicaoId;
    }

    public TipoSanguineo tipoSanguineo() {
        return tipoSanguineo;
    }

    public Componente componente() {
        return componente;
    }

    public Quantidade quantidadeSolicitada() {
        return quantidadeSolicitada;
    }

    public List<ItemAlocado> itens() {
        return List.copyOf(itens);
    }

    public int quantidadeAlocada() {
        return itens.size();
    }

    public StatusAlocacao status() {
        return status;
    }
}
