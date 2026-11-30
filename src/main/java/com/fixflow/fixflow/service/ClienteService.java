package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.*;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Cliente;
import com.fixflow.fixflow.model.Perfil;
import com.fixflow.fixflow.model.Usuario;
import com.fixflow.fixflow.repository.ClienteRepository;
import com.fixflow.fixflow.repository.EquipamentoRepository;
import com.fixflow.fixflow.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipamentoRepository equipamentoRepository;
    private final PermissaoService permissaoService;
    private final ValidacaoService validacao;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        return clienteRepository.findAll(Sort.by("nome")).stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(Integer id) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        return paraDTO(carregar(id));
    }

    @Transactional
    public ClienteResponse cadastrar(ClienteRequest entrada) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        ClienteRequest request = entrada.normalizado();
        validacao.validar(request);

        if (clienteRepository.existsByCpfCnpj(request.cpfCnpj())) {
            throw new RegraNegocioException("Já existe um cliente com este CPF/CNPJ.");
        }

        Cliente cliente = new Cliente();
        aplicar(cliente, request);
        clienteRepository.save(cliente);
        return paraDTO(cliente);
    }

    @Transactional
    public ClienteResponse atualizar(Integer id, ClienteRequest entrada) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        Cliente cliente = carregar(id);
        ClienteRequest request = entrada.normalizado();
        validacao.validar(request);

        if (clienteRepository.existsByCpfCnpjAndIdNot(request.cpfCnpj(), id)) {
            throw new RegraNegocioException("Já existe outro cliente com este CPF/CNPJ.");
        }

        aplicar(cliente, request);
        usuarioRepository.findByClienteId(id).ifPresent(u -> u.setNome(request.nome()));
        return paraDTO(cliente);
    }

    @Transactional
    public void criarAcesso(Integer idCliente, AcessoRequest entrada) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        Cliente cliente = carregar(idCliente);

        if (usuarioRepository.existsByClienteId(idCliente)) {
            throw new RegraNegocioException("Este cliente já possui acesso ao sistema.");
        }
        AcessoRequest acesso = entrada.normalizado();
        validacao.validar(acesso);
        if (usuarioRepository.existsByEmail(acesso.email())) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(cliente.getNome());
        usuario.setEmail(acesso.email());
        usuario.setSenhaHash(encoder.encode(acesso.senha()));
        usuario.setPerfil(Perfil.CLIENTE);
        usuario.setCliente(cliente);
        usuarioRepository.save(usuario);
    }

    @Transactional
    public void excluir(Integer id) {
        permissaoService.exigirPerfil(Perfil.ADMIN);
        Cliente cliente = carregar(id);

       if (equipamentoRepository.existsByClienteId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir: o cliente possui equipamentos e/ou ordens de serviço vinculados.");
        }

        usuarioRepository.findByClienteId(id).ifPresent(usuarioRepository::delete);
        usuarioRepository.flush();
        clienteRepository.delete(cliente);
    }

    private Cliente carregar(Integer id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));
    }

    private void aplicar(Cliente c, ClienteRequest f) {
        c.setNome(f.nome());
        c.setCpfCnpj(f.cpfCnpj());
        c.setTelefone(f.telefone());
        c.setEmail(f.email());
        c.setEndereco(f.endereco());
    }

    private ClienteResponse paraDTO(Cliente c) {
        return new ClienteResponse(c.getId(), c.getNome(), c.getCpfCnpj(), c.getTelefone(),
                c.getEmail(), c.getEndereco(), usuarioRepository.existsByClienteId(c.getId()));
    }
}