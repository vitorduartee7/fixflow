package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.Equipamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EquipamentoRepository extends JpaRepository<Equipamento, Integer> {

    boolean existsByNumeroSerie(String numeroSerie);

    List<Equipamento> findByClienteIdOrderByIdAsc(Integer idCliente);

    Optional<Equipamento> findByIdAndClienteId(Integer id, Integer idCliente);

    boolean existsByClienteId(Integer idCliente);

    boolean existsByNumeroSerieAndIdNot(String numeroSerie, Integer id);

    /** Equipamentos presentes em ordens que o técnico aceitou. */
    @Query("""
            select e from Equipamento e
             where exists (select 1 from OrdemServico o
                            where o.equipamento = e and o.tecnico.id = :idTecnico)
             order by e.id
            """)
    List<Equipamento> findAtendidosPorTecnico(@Param("idTecnico") Integer idTecnico);
}