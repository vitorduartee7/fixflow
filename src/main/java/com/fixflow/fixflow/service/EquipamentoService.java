package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.*;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Cliente;
import com.fixflow.fixflow.model.Equipamento;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.repository.ClienteRepository;
import com.fixflow.fixflow.repository.EquipamentoRepository;
import com.fixflow.fixflow.repository.OrdemServicoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Admin: todos os equipamentos. Cliente: somente os próprios.
 * O acesso do técnico (equipamentos das suas ordens) entra na Fase 5.
 */
@Service
@RequiredArgsConstructor
public class EquipamentoService {

    private final EquipamentoRepository equipamentos;
    private final ClienteRepository clientes;
    private final OrdemServicoRepository ordens;
    private final PermissaoService permissao;
    private final ValidacaoService validacao;

    @Transactional(readOnly = true)
    public List<EquipamentoResponse> listar() {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE, Perfil.TECNICO);
        List<Equipamento> lista = switch (usuario.perfil()) {
            case ADMIN -> equipamentos.findAll(Sort.by("id"));
            case CLIENTE -> equipamentos.findByClienteIdOrderByIdAsc(usuario.idCliente());
            case TECNICO -> equipamentos.findAtendidosPorTecnico(usuario.idTecnico());
        };
        return lista.stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public EquipamentoResponse buscar(Integer id) {
        return paraDTO(carregarParaLeitura(id));
    }

    @Transactional
    public EquipamentoResponse cadastrar(EquipamentoRequest entrada, Integer idClienteInformado) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE);
        EquipamentoRequest form = entrada.normalizado();
        validacao.validar(form);

        Integer idDono = usuario.perfil() == Perfil.CLIENTE ? usuario.idCliente() : idClienteInformado;
        if (idDono == null) {
            throw new RegraNegocioException("Informe o cliente dono do equipamento.");
        }
        Cliente dono = clientes.findById(idDono)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));

        if (equipamentos.existsByNumeroSerie(form.numeroSerie())) {
            throw new RegraNegocioException("Já existe um equipamento com este número de série.");
        }

        Equipamento equipamento = new Equipamento();
        aplicar(equipamento, form);
        equipamento.setCliente(dono);
        equipamentos.save(equipamento);
        return paraDTO(equipamento);
    }

    @Transactional
    public EquipamentoResponse atualizar(Integer id, EquipamentoRequest entrada) {
        Equipamento equipamento = carregar(id);
        EquipamentoRequest form = entrada.normalizado();
        validacao.validar(form);

        if (equipamentos.existsByNumeroSerieAndIdNot(form.numeroSerie(), id)) {
            throw new RegraNegocioException("Já existe outro equipamento com este número de série.");
        }

        aplicar(equipamento, form);
        return paraDTO(equipamento);
    }

    @Transactional
    public EquipamentoResponse registrarEntrada(Integer id, LocalDate data) {
        permissao.exigirPerfil(Perfil.ADMIN);
        Equipamento equipamento = carregar(id);

        LocalDate dataEntrada = data != null ? data : LocalDate.now();
        if (dataEntrada.isAfter(LocalDate.now())) {
            throw new RegraNegocioException("A data de entrada não pode ser futura.");
        }
        equipamento.setDataEntrada(dataEntrada);
        return paraDTO(equipamento);
    }

    @Transactional
    public void excluir(Integer id) {
        Equipamento equipamento = carregar(id);

        if (ordens.existsByEquipamentoId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir: o equipamento possui ordens de serviço vinculadas.");
        }
        equipamentos.delete(equipamento);
    }

    private Equipamento carregar(Integer id) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE);
        Optional<Equipamento> encontrado = usuario.perfil() == Perfil.ADMIN
                ? equipamentos.findById(id)
                : equipamentos.findByIdAndClienteId(id, usuario.idCliente());
        return encontrado.orElseThrow(() -> new RegraNegocioException("Equipamento não encontrado."));
    }

    private Equipamento carregarParaLeitura(Integer id) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE, Perfil.TECNICO);
        Optional<Equipamento> encontrado = switch (usuario.perfil()) {
            case ADMIN -> equipamentos.findById(id);
            case CLIENTE -> equipamentos.findByIdAndClienteId(id, usuario.idCliente());
            case TECNICO -> equipamentos.findById(id)
                    .filter(e -> ordens.existsByEquipamentoIdAndTecnicoId(id, usuario.idTecnico()));
        };
        return encontrado.orElseThrow(() -> new RegraNegocioException("Equipamento não encontrado."));
    }

    private void aplicar(Equipamento e, EquipamentoRequest f) {
        e.setTipo(f.tipo());
        e.setMarca(f.marca());
        e.setModelo(f.modelo());
        e.setNumeroSerie(f.numeroSerie());
    }

    private EquipamentoResponse paraDTO(Equipamento e) {
        return new EquipamentoResponse(e.getId(), e.getTipo(), e.getMarca(), e.getModelo(),
                e.getNumeroSerie(), e.getDataEntrada(),
                e.getCliente().getId(), e.getCliente().getNome());
    }
}