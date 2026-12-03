package com.rotavital.tuguy.repository;

import com.rotavital.tuguy.model.bolsahemocomponente;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import jakarta.persistence.LockModeType;

@Repository
public interface bolsahemocomponenterepository extends JpaRepository<bolsahemocomponente, Long> {
    @Override
    @EntityGraph(attributePaths = "hospitalEstoque")
    List<bolsahemocomponente> findAll();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"hospitalEstoque", "requisicao"})
    @Query("select bolsa from bolsahemocomponente bolsa")
    List<bolsahemocomponente> findAllForAlocacao();

    long countByRequisicao_Id(Long requisicaoId);

    List<bolsahemocomponente> findAllByHospitalEstoque_Id(Long hospitalId);

    boolean existsByCodigoIgnoreCase(String codigo);

    List<bolsahemocomponente> findAllByRequisicao_IdAndStatusIgnoreCase(Long requisicaoId, String status);

    List<bolsahemocomponente> findAllByStatusIgnoreCase(String status);
}
