package com.rotavital.tuguy.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.rotavital.tuguy.model.requisicao;
import com.rotavital.tuguy.repository.requisicaorepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

@Service
public class requisicaoservice {

    private final requisicaorepository Repository;
    private final FilaRequisicoes fila = new FilaRequisicoes();
    private final Counter requisicoesCriadas;

    public requisicaoservice(requisicaorepository Repository, MeterRegistry registry) {
        this.Repository = Repository;
        this.requisicoesCriadas = Counter.builder("rotavital.requisicoes.criadas")
            .description("Total de novas requisicoes cadastradas com sucesso")
            .register(registry);
    }

    public requisicao salvar(requisicao requisicao) {
    boolean novaRequisicao = requisicao.getId() == null;

    requisicao requisicaoSalva = Repository.save(requisicao);

    if (novaRequisicao) {
        requisicoesCriadas.increment();
    }

    return requisicaoSalva;
}

    public List<requisicao> listarTodos() {
        return Repository.findAll();
    }

    public requisicao buscarPorId(Long id) {
        return Repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Requisição não encontrada com o id: " + id));
    }

    @Transactional
    public int atualizarCodigoHospitalDestino(String codigoAntigo, String novoCodigo) {
        return Repository.atualizarCodigoHospitalDestino(codigoAntigo, novoCodigo);
    }

    public void deletar(Long id) {
        Repository.deleteById(id);
    }

    public requisicao consultarProxima() {
        return fila.consultarInicio();
    }

    public requisicao retirarProxima() {
        return fila.desenfileirar();
    }
}
