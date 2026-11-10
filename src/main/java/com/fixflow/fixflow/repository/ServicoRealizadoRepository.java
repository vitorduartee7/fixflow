package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.ServicoRealizado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ServicoRealizadoRepository extends JpaRepository<ServicoRealizado, Integer> {

    List<ServicoRealizado> findByOrdemIdOrderByDataExecucaoAscIdAsc(Integer idOrdem);

    @Query("select coalesce(sum(s.valor), 0) from ServicoRealizado s where s.ordem.id = :idOrdem")
    BigDecimal somarValorPorOrdem(@Param("idOrdem") Integer idOrdem);
}