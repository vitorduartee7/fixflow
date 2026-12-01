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

    List<OrdemServico> findByStatusAndTecnicoIsNullOrderByDataAberturaAsc(StatusOrdem status);

    boolean existsByEquipamentoId(Integer idEquipamento);

    boolean existsByTecnicoId(Integer idTecnico);

    boolean existsByEquipamentoIdAndStatusIn(Integer idEquipamento, Collection<StatusOrdem> status);

    boolean existsByEquipamentoIdAndTecnicoId(Integer idEquipamento, Integer idTecnico);

    @Query("""
        select o from OrdemServico o
        order by o.dataAbertura desc, o.id desc
        """)
    List<OrdemServico> listarTodas();

    @Query("""
        select o from OrdemServico o
        where o.cliente.id = :idCliente
        order by o.dataAbertura desc, o.id desc
        """)
    List<OrdemServico> listarDoCliente(@Param("idCliente") Integer idCliente);

    @Query("""
        select o from OrdemServico o
        where o.tecnico.id = :idTecnico
        order by o.dataAbertura desc, o.id desc
        """)
    List<OrdemServico> listarDoTecnico(@Param("idTecnico") Integer idTecnico);

    @Query("""
            select o from OrdemServico o
              inner join o.cliente c
              inner join o.equipamento e
             where lower(c.nome) like lower(concat('%', :termo, '%'))
                or lower(concat(e.tipo, ' ', e.marca, ' ', e.modelo, ' ', e.numeroSerie))
                   like lower(concat('%', :termo, '%'))
             order by o.dataAbertura desc, o.id desc
            """)
    List<OrdemServico> buscar(@Param("termo") String termo);

    @Query("""
            select o from OrdemServico o
              inner join o.cliente c
              inner join o.equipamento e
             where c.id = :idCliente
               and (lower(c.nome) like lower(concat('%', :termo, '%'))
                or lower(concat(e.tipo, ' ', e.marca, ' ', e.modelo, ' ', e.numeroSerie))
                   like lower(concat('%', :termo, '%')))
             order by o.dataAbertura desc, o.id desc
            """)
    List<OrdemServico> buscarDoCliente(@Param("idCliente") Integer idCliente, @Param("termo") String termo);

    @Query("""
            select o from OrdemServico o
              inner join o.cliente c
              inner join o.equipamento e
             where o.tecnico.id = :idTecnico
               and (lower(c.nome) like lower(concat('%', :termo, '%'))
                or lower(concat(e.tipo, ' ', e.marca, ' ', e.modelo, ' ', e.numeroSerie))
                   like lower(concat('%', :termo, '%')))
             order by o.dataAbertura desc, o.id desc
            """)
    List<OrdemServico> buscarDoTecnico(@Param("idTecnico") Integer idTecnico, @Param("termo") String termo);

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