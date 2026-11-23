package com.fixflow.fixflow.repository;

import com.fixflow.fixflow.model.OrdemServico;
import com.fixflow.fixflow.model.StatusOrdem;
import com.fixflow.fixflow.model.Tecnico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface OrdemServicoRepository extends JpaRepository<OrdemServico, Integer> {

    List<OrdemServico> findByClienteIdOrderByDataAberturaDesc(Integer idCliente);

    List<OrdemServico> findByTecnicoIdOrderByDataAberturaDesc(Integer idTecnico);

    List<OrdemServico> findByStatusAndTecnicoIsNullOrderByDataAberturaAsc(StatusOrdem status);

    List<OrdemServico> findAllByOrderByDataAberturaDesc();

    boolean existsByEquipamentoId(Integer idEquipamento);

    boolean existsByClienteId(Integer idCliente);

    boolean existsByTecnicoId(Integer idTecnico);

    boolean existsByEquipamentoIdAndStatusIn(Integer idEquipamento, Collection<StatusOrdem> status);

    boolean existsByEquipamentoIdAndTecnicoId(Integer idEquipamento, Integer idTecnico);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update OrdemServico o
               set o.tecnico = :tecnico, o.status = :emAndamento
             where o.id = :id and o.tecnico is null and o.status = :aberta
            """)
    int aceitarOrdem(@Param("id") Integer id,
                     @Param("tecnico") Tecnico tecnico,
                     @Param("emAndamento") StatusOrdem emAndamento,
                     @Param("aberta") StatusOrdem aberta);

    default int aceitar(Integer id, Tecnico tecnico) {
        return aceitarOrdem(id, tecnico, StatusOrdem.EM_ANDAMENTO, StatusOrdem.ABERTA);
    }
}