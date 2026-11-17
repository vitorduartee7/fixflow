package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.Equipamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipamentoRepository extends JpaRepository<Equipamento, Integer> {

    boolean existsByNumeroSerie(String numeroSerie);

    List<Equipamento> findByClienteIdOrderByIdAsc(Integer idCliente);

    Optional<Equipamento> findByIdAndClienteId(Integer id, Integer idCliente);

    boolean existsByClienteId(Integer idCliente);

    boolean existsByNumeroSerieAndIdNot(String numeroSerie, Integer id);
}