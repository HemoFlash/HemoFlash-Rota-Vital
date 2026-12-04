package com.rotavital.tuguy.contextos.estoque.infrastructure;

import com.rotavital.tuguy.contextos.alocacao.application.BolsasAlocacaoPort;
import com.rotavital.tuguy.contextos.alocacao.domain.Alocacao;
import com.rotavital.tuguy.contextos.alocacao.domain.BolsaCandidata;
import com.rotavital.tuguy.contextos.alocacao.domain.Componente;
import com.rotavital.tuguy.contextos.alocacao.domain.TipoSanguineo;
import com.rotavital.tuguy.contextos.alocacao.domain.Validade;
import com.rotavital.tuguy.model.bolsahemocomponente;
import com.rotavital.tuguy.model.requisicao;
import com.rotavital.tuguy.repository.bolsahemocomponenterepository;
import com.rotavital.tuguy.service.requisicaoservice;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class BolsaAlocacaoAdapter implements BolsasAlocacaoPort {

    private final bolsahemocomponenterepository bolsas;
    private final requisicaoservice requisicoes;

    public BolsaAlocacaoAdapter(bolsahemocomponenterepository bolsas, requisicaoservice requisicoes) {
        this.bolsas = bolsas;
        this.requisicoes = requisicoes;
    }

    @Override
    public List<BolsaCandidata> buscarCandidatas(Long requisicaoId) {
        return bolsas.findAllForAlocacao().stream()
                .filter(bolsa -> ("DISPONIVEL".equalsIgnoreCase(bolsa.getStatus())
                        && bolsa.getRequisicao() == null) || pertenceA(bolsa, requisicaoId))
                .map(this::paraDominio)
                .toList();
    }

    @Override
    public void persistir(Alocacao alocacao) {
        Map<Long, bolsahemocomponente> estoque = bolsas.findAllForAlocacao().stream()
                .collect(Collectors.toMap(bolsahemocomponente::getId, Function.identity()));
        Set<Long> selecionadas = alocacao.itens().stream()
                .map(item -> item.bolsaId())
                .collect(Collectors.toSet());
        requisicao requisicao = requisicoes.buscarPorId(alocacao.requisicaoId());
        LocalDate hoje = LocalDate.now();

        for (bolsahemocomponente bolsa : estoque.values()) {
            if (pertenceA(bolsa, alocacao.requisicaoId()) && !selecionadas.contains(bolsa.getId())) {
                bolsa.setRequisicao(null);
                bolsa.setStatus(bolsa.estaVencida() ? "VENCIDA" : "DISPONIVEL");
            }
        }

        for (Long bolsaId : selecionadas) {
            bolsahemocomponente bolsa = estoque.get(bolsaId);
            if (bolsa == null) {
                throw new IllegalStateException("Uma bolsa selecionada não está mais no estoque: " + bolsaId);
            }
            boolean jaPertenceARequisicao = pertenceA(bolsa, alocacao.requisicaoId());
            if (!jaPertenceARequisicao && !bolsa.estaDisponivel()) {
                throw new IllegalStateException("A bolsa não está mais disponível para alocação: " + bolsaId);
            }
            if (bolsa.getDataValidade() == null || bolsa.getDataValidade().isBefore(hoje)) {
                throw new IllegalStateException("A bolsa venceu antes da confirmação: " + bolsaId);
            }
            bolsa.setRequisicao(requisicao);
            bolsa.setStatus("ALOCADA");
        }

        bolsas.saveAll(estoque.values());
    }

    private BolsaCandidata paraDominio(bolsahemocomponente bolsa) {
        return new BolsaCandidata(
                bolsa.getId(),
                bolsa.getCodigo(),
                new TipoSanguineo(bolsa.getTipoSanguineo()),
                new Componente(bolsa.getComponente()),
                new Validade(bolsa.getDataValidade()),
                "DISPONIVEL".equalsIgnoreCase(bolsa.getStatus()) && bolsa.getRequisicao() == null,
                bolsa.getRequisicao() == null ? null : bolsa.getRequisicao().getId());
    }

    private boolean pertenceA(bolsahemocomponente bolsa, Long requisicaoId) {
        return bolsa.getRequisicao() != null
                && requisicaoId.equals(bolsa.getRequisicao().getId())
                && "ALOCADA".equalsIgnoreCase(bolsa.getStatus());
    }
}
