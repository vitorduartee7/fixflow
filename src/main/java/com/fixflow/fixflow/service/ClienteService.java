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

    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    private final EquipamentoRepository equipamentos;
    private final PermissaoService permissao;
    private final ValidacaoService validacao;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<ClienteResponse> listar() {
        permissao.exigirPerfil(Perfil.ADMIN);
        return clientes.findAll(Sort.by("nome")).stream().map(this::paraDTO).toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(Integer id) {
        permissao.exigirPerfil(Perfil.ADMIN);
        return paraDTO(carregar(id));
    }

    @Transactional
    public ClienteResponse cadastrar(ClienteRequest entrada) {
        permissao.exigirPerfil(Perfil.ADMIN);
        ClienteRequest form = entrada.normalizado();
        validacao.validar(form);

        if (clientes.existsByCpfCnpj(form.cpfCnpj())) {
            throw new RegraNegocioException("Já existe um cliente com este CPF/CNPJ.");
        }

        Cliente cliente = new Cliente();
        aplicar(cliente, form);
        clientes.save(cliente);
        return paraDTO(cliente);
    }

    @Transactional
    public ClienteResponse atualizar(Integer id, ClienteRequest entrada) {
        permissao.exigirPerfil(Perfil.ADMIN);
        Cliente cliente = carregar(id);
        ClienteRequest form = entrada.normalizado();
        validacao.validar(form);

        if (clientes.existsByCpfCnpjAndIdNot(form.cpfCnpj(), id)) {
            throw new RegraNegocioException("Já existe outro cliente com este CPF/CNPJ.");
        }

        aplicar(cliente, form);
        // Mantém o nome do usuário de acesso em sincronia (entidade gerenciada, sem save explícito).
        usuarios.findByClienteId(id).ifPresent(u -> u.setNome(form.nome()));
        return paraDTO(cliente);
    }

    /** Cria o acesso ao sistema para um cliente já cadastrado (ex.: atendido no balcão). */
    @Transactional
    public void criarAcesso(Integer idCliente, AcessoRequest entrada) {
        permissao.exigirPerfil(Perfil.ADMIN);
        Cliente cliente = carregar(idCliente);

        if (usuarios.existsByClienteId(idCliente)) {
            throw new RegraNegocioException("Este cliente já possui acesso ao sistema.");
        }
        AcessoRequest acesso = entrada.normalizado();
        validacao.validar(acesso);
        if (usuarios.existsByEmail(acesso.email())) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(cliente.getNome());
        usuario.setEmail(acesso.email());
        usuario.setSenhaHash(encoder.encode(acesso.senha()));
        usuario.setPerfil(Perfil.CLIENTE);
        usuario.setCliente(cliente);
        usuarios.save(usuario);
    }

    @Transactional
    public void excluir(Integer id) {
        permissao.exigirPerfil(Perfil.ADMIN);
        Cliente cliente = carregar(id);

       if (equipamentos.existsByClienteId(id)) {
            throw new RegraNegocioException(
                    "Não é possível excluir: o cliente possui equipamentos e/ou ordens de serviço vinculados.");
        }

        usuarios.findByClienteId(id).ifPresent(usuarios::delete);
        usuarios.flush();
        clientes.delete(cliente);
    }

    private Cliente carregar(Integer id) {
        return clientes.findById(id)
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
                c.getEmail(), c.getEndereco(), usuarios.existsByClienteId(c.getId()));
    }
}