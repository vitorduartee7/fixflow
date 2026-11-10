package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.OrdemServico;
import com.fixflow.fixflow.model.StatusOrdem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrdemServicoRepository extends JpaRepository<OrdemServico, Integer> {

    List<OrdemServico> findByClienteIdOrderByDataAberturaDesc(Integer idCliente);

    List<OrdemServico> findByTecnicoIdOrderByDataAberturaDesc(Integer idTecnico);

    List<OrdemServico> findByStatusAndTecnicoIsNullOrderByDataAberturaAsc(StatusOrdem status);

    List<OrdemServico> findAllByOrderByDataAberturaDesc();

    boolean existsByEquipamentoId(Integer idEquipamento);

    boolean existsByClienteId(Integer idCliente);

    boolean existsByTecnicoId(Integer idTecnico);
}