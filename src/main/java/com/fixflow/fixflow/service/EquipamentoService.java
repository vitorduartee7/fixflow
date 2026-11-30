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

@Service
@RequiredArgsConstructor
public class EquipamentoService {

    private final EquipamentoRepository equipamentoRepository;
    private final ClienteRepository clienteRepository;
    private final OrdemServicoRepository ordemServicoRepository;
    private final PermissaoService permissao;
    private final ValidacaoService validacao;

    @Transactional(readOnly = true)
    public List<EquipamentoResponse> listar() {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE, Perfil.TECNICO);
        List<Equipamento> lista = switch (usuario.perfil()) {
            case ADMIN -> equipamentoRepository.findAll(Sort.by("id"));
            case CLIENTE -> equipamentoRepository.findByClienteIdOrderByIdAsc(usuario.idCliente());
            case TECNICO -> equipamentoRepository.findAtendidosPorTecnico(usuario.idTecnico());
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
        EquipamentoRequest request = entrada.normalizado();
        validacao.validar(request);

        Integer idDono = usuario.perfil() == Perfil.CLIENTE ? usuario.idCliente() : idClienteInformado;
        if (idDono == null) {
            throw new RegraNegocioException("Informe o cliente dono do equipamento.");
        }
        Cliente dono = clienteRepository.findById(idDono)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));

        if (equipamentoRepository.existsByNumeroSerie(request.numeroSerie())) {
            throw new RegraNegocioException("Já existe um equipamento com este número de série.");
        }

        Equipamento equipamento = new Equipamento();
        aplicar(equipamento, request);
        equipamento.setCliente(dono);
        equipamentoRepository.save(equipamento);
        return paraDTO(equipamento);
    }

    @Transactional
    public EquipamentoResponse atualizar(Integer id, EquipamentoRequest entrada) {
        Equipamento equipamento = carregar(id);
        EquipamentoRequest request = entrada.normalizado();
        validacao.validar(request);

        if (equipamentoRepository.existsByNumeroSerieAndIdNot(request.numeroSerie(), id)) {
            throw new RegraNegocioException("Já existe outro equipamento com este número de série.");
        }

        aplicar(equipamento, request);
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

        if (ordemServicoRepository.existsByEquipamentoId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir: o equipamento possui ordens de serviço vinculadas.");
        }
        equipamentoRepository.delete(equipamento);
    }

    private Equipamento carregar(Integer id) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE);
        Optional<Equipamento> encontrado = usuario.perfil() == Perfil.ADMIN
                ? equipamentoRepository.findById(id)
                : equipamentoRepository.findByIdAndClienteId(id, usuario.idCliente());
        return encontrado.orElseThrow(() -> new RegraNegocioException("Equipamento não encontrado."));
    }

    private Equipamento carregarParaLeitura(Integer id) {
        UsuarioLogado usuario = permissao.exigirPerfil(Perfil.ADMIN, Perfil.CLIENTE, Perfil.TECNICO);
        Optional<Equipamento> encontrado = switch (usuario.perfil()) {
            case ADMIN -> equipamentoRepository.findById(id);
            case CLIENTE -> equipamentoRepository.findByIdAndClienteId(id, usuario.idCliente());
            case TECNICO -> equipamentoRepository.findById(id)
                    .filter(e -> ordemServicoRepository.existsByEquipamentoIdAndTecnicoId(id, usuario.idTecnico()));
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