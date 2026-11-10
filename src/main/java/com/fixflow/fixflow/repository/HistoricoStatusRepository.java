package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.HistoricoStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoStatusRepository extends JpaRepository<HistoricoStatus, Integer> {

    List<HistoricoStatus> findByOrdemIdOrderByDataHoraAscIdAsc(Integer idOrdem);
}