package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.AcessoRequest;
import com.fixflow.fixflow.model.Perfil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final PermissaoService permissao;
    private final ValidacaoService validacao;
    private final AuthService authService;

    public void cadastrarAdministrador(String nome, AcessoRequest entrada) {
        permissao.exigirPerfil(Perfil.ADMIN);
        AcessoRequest acesso = entrada.normalizado();
        validacao.validar(acesso);
        authService.criarAdmin(nome, acesso.email(), acesso.senha());
    }
}