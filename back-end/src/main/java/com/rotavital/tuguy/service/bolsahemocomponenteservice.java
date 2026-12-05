package com.rotavital.tuguy.service;

import com.rotavital.tuguy.model.bolsahemocomponente;
import com.rotavital.tuguy.model.hospital;
import com.rotavital.tuguy.model.requisicao;
import com.rotavital.tuguy.repository.bolsahemocomponenterepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class bolsahemocomponenteservice {

    private final bolsahemocomponenterepository repository;
    private final CompatibilidadeABOService compatibilidadeABOService;
    private final bolsahemocomponentefefoservice fefoService;
    private final EspalhamentoHash indiceHash;

    @Autowired
    public bolsahemocomponenteservice(bolsahemocomponenterepository repository,
                                      CompatibilidadeABOService compatibilidadeABOService,
                                      bolsahemocomponentefefoservice fefoService,
                                      EspalhamentoHash indiceHash) {
        this.repository = repository;
        this.compatibilidadeABOService = compatibilidadeABOService;
        this.fefoService = fefoService;
        this.indiceHash = indiceHash;
    }

    @PostConstruct
    public void reconstruirIndiceHash() {
        indiceHash.reconstruir(repository.findAll());
    }

    public bolsahemocomponente criar(bolsahemocomponente bolsa) {
        if (bolsa == null) {
            throw new IllegalArgumentException("Bolsa não pode ser nula");
        }

        if (bolsa.getCodigo() != null && !bolsa.getCodigo().isBlank()) {
            String codigoNormalizado = bolsa.getCodigo().trim();
            if (repository.existsByCodigoIgnoreCase(codigoNormalizado)) {
                throw new IllegalArgumentException("Já existe uma bolsa cadastrada com este código.");
            }
            bolsa.setCodigo(codigoNormalizado);
        }

        bolsa.setStatus(bolsa.getRequisicao() == null ? "DISPONIVEL" : "ALOCADA");
        bolsahemocomponente salva = repository.save(bolsa);
        if (salva.getCodigo() == null || salva.getCodigo().isBlank()) {
            salva.setCodigo("BOLSA-" + salva.getId());
            salva = repository.save(salva);
        }
        indiceHash.inserir(salva);
        return salva;
    }

    public List<bolsahemocomponente> listarTodos() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Map<Long, String> codigosAlocadosPorRequisicao() {
        Map<Long, String> codigosPorRequisicao = new HashMap<>();
        repository.findAllByStatusIgnoreCase("ALOCADA").stream()
                .filter(bolsa -> bolsa.getRequisicao() != null)
                .sorted((primeira, segunda) -> Long.compare(segunda.getId(), primeira.getId()))
                .forEach(bolsa -> codigosPorRequisicao.putIfAbsent(
                        bolsa.getRequisicao().getId(), bolsa.getCodigo()));
        return codigosPorRequisicao;
    }

    public boolean existePorRequisicao(Long requisicaoId) {
        return repository.countByRequisicao_Id(requisicaoId) > 0;
    }

    public boolean temBolsaAlocada(Long requisicaoId) {
        return !repository.findAllByRequisicao_IdAndStatusIgnoreCase(requisicaoId, "ALOCADA").isEmpty();
    }

    public List<bolsahemocomponente> listarAlocadasPorRequisicao(Long requisicaoId) {
        return repository.findAllByRequisicao_IdAndStatusIgnoreCase(requisicaoId, "ALOCADA");
    }

    public void atualizarHospitalEstoque(Long hospitalId, hospital novoHospital) {
        List<bolsahemocomponente> bolsas = repository.findAllByHospitalEstoque_Id(hospitalId);
        bolsas.forEach(bolsa -> bolsa.setHospitalEstoque(novoHospital));
        repository.saveAll(bolsas);
    }

    public List<bolsahemocomponente> testeABO(String tipoRequisicao) {
        List<bolsahemocomponente> compativeis = repository.findAll().stream()
                .filter(bolsa -> compatibilidadeABOService.testeABO(
                        tipoRequisicao, bolsa.getTipoSanguineo()))
                .toList();
        return fefoService.listarEmOrdemFefo(compativeis);
    }

    public List<bolsahemocomponente> consultarPorHashCompatibilidadeFefo(requisicao requisicao) {
        if (requisicao == null) {
            return List.of();
        }

        if (requisicao.getComponente() == null || requisicao.getComponente().isBlank()) {
            return List.of();
        }

        List<bolsahemocomponente> candidatas = indiceHash.consultarPorTipos(
                compatibilidadeABOService.tiposDoadoresCompativeis(requisicao.getTipoSanguineo()),
                requisicao.getComponente());
        candidatas = candidatas.stream()
                .filter(bolsa -> bolsa.estaDisponivel()
                        || bolsa.getRequisicao() != null
                        && requisicao.getId().equals(bolsa.getRequisicao().getId()))
                .filter(bolsa -> !bolsa.estaVencida())
                .filter(bolsa -> compatibilidadeABOService.testeABO(
                        requisicao.getTipoSanguineo(), bolsa.getTipoSanguineo()))
                .toList();
        return fefoService.listarEmOrdemFefo(candidatas);
    }

    @Transactional
    public bolsahemocomponente alocar(Long bolsaId, requisicao requisicao) {
        if (bolsaId == null || requisicao == null || requisicao.getId() == null) {
            throw new IllegalArgumentException("Requisição válida é obrigatória para alocar uma bolsa");
        }

        bolsahemocomponente bolsa = repository.findById(bolsaId)
                .orElseThrow(() -> new IllegalArgumentException("Bolsa não encontrada com o id: " + bolsaId));

        if (!bolsa.estaDisponivel() && (bolsa.getRequisicao() == null
                || !requisicao.getId().equals(bolsa.getRequisicao().getId()))) {
            throw new IllegalStateException("A bolsa não está mais disponível para alocação");
        }

        if (!compatibilidadeABOService.testeABO(requisicao.getTipoSanguineo(), bolsa.getTipoSanguineo())) {
            throw new IllegalArgumentException("A bolsa não é compatível com o tipo sanguíneo da requisição");
        }
        if (requisicao.getComponente() != null && !requisicao.getComponente().isBlank()
                && !EspalhamentoHash.normalizarComponente(requisicao.getComponente())
                        .equals(EspalhamentoHash.normalizarComponente(bolsa.getComponente()))) {
            throw new IllegalArgumentException("O componente da bolsa não corresponde à requisição");
        }

        List<bolsahemocomponente> candidatas = consultarPorHashCompatibilidadeFefo(requisicao);
        if (candidatas.isEmpty() || !bolsaId.equals(candidatas.get(0).getId())) {
            throw new IllegalStateException("A alocação deve respeitar a bolsa compatível disponível com validade mais próxima");
        }

        List<bolsahemocomponente> alocacoesAnteriores =
                repository.findAllByRequisicao_IdAndStatusIgnoreCase(requisicao.getId(), "ALOCADA");
        for (bolsahemocomponente alocacaoAnterior : alocacoesAnteriores) {
            if (!alocacaoAnterior.getId().equals(bolsaId)) {
                alocacaoAnterior.setRequisicao(null);
                alocacaoAnterior.setStatus(alocacaoAnterior.estaVencida() ? "VENCIDA" : "DISPONIVEL");
                indiceHash.remover(alocacaoAnterior);
                repository.save(alocacaoAnterior);
                indiceHash.inserir(alocacaoAnterior);
            }
        }

        bolsa.setRequisicao(requisicao);
        bolsa.setStatus("ALOCADA");
        indiceHash.remover(bolsa);
        bolsahemocomponente alocada = repository.save(bolsa);
        indiceHash.inserir(alocada);
        return alocada;
    }

    @Transactional
    public bolsahemocomponente alocarProximaFefo(requisicao requisicao) {
        List<bolsahemocomponente> candidatas = consultarPorHashCompatibilidadeFefo(requisicao);
        if (candidatas.isEmpty()) {
            throw new IllegalStateException("Não existem hemocomponentes compatíveis disponíveis");
        }
        return alocar(candidatas.get(0).getId(), requisicao);
    }

    public Optional<bolsahemocomponente> buscarPorId(Long id) {
        return repository.findById(id);
    }

    public bolsahemocomponente atualizar(Long id, bolsahemocomponente bolsaAtualizada) {
        if (id == null || bolsaAtualizada == null) {
            throw new IllegalArgumentException("ID e bolsa são obrigatórios");
        }

        bolsahemocomponente existente = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bolsa não encontrada para o ID informado"));
        bolsaAtualizada.setId(id);
        bolsaAtualizada.setCodigo(existente.getCodigo());
        bolsaAtualizada.setRequisicao(existente.getRequisicao());
        bolsaAtualizada.setStatus(existente.getRequisicao() == null ? "DISPONIVEL" : "ALOCADA");
        indiceHash.remover(existente);
        bolsahemocomponente atualizada = repository.save(bolsaAtualizada);
        indiceHash.inserir(atualizada);
        return atualizada;
    }

    public boolean deletar(Long id) {
        if (id == null) {
            return false;
        }

        if (!repository.existsById(id)) {
            return false;
        }

        repository.findById(id).ifPresent(indiceHash::remover);
        repository.deleteById(id);
        return true;
    }

    public List<bolsahemocomponente> listarDisponiveis() {
        return repository.findAll().stream()
                .filter(bolsahemocomponente::estaDisponivel)
                .toList();
    }

    public List<bolsahemocomponente> listarParaAlocacao(
            Long requisicaoId, String tipoSanguineo, String componente) {
        if (requisicaoId == null || tipoSanguineo == null || tipoSanguineo.isBlank()
                || componente == null || componente.isBlank()) {
            return List.of();
        }

        String componenteNormalizado = EspalhamentoHash.normalizarComponente(componente);
        return repository.findAll().stream()
                .filter(bolsahemocomponente::estaDisponivel)
                .filter(bolsa -> bolsa.getDataValidade() != null
                        && !bolsa.getDataValidade().isBefore(LocalDate.now()))
                .filter(bolsa -> compatibilidadeABOService.testeABO(
                        tipoSanguineo, bolsa.getTipoSanguineo()))
                .filter(bolsa -> componenteNormalizado.equals(
                        EspalhamentoHash.normalizarComponente(bolsa.getComponente())))
                .sorted(Comparator.comparing(bolsahemocomponente::getDataValidade)
                        .thenComparing(bolsa -> bolsa.getCodigo() == null ? "" : bolsa.getCodigo(),
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(bolsahemocomponente::getId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }
}
