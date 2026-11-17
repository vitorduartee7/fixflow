package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.UsuarioLogado;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Perfil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
public class PermissaoService {

    private final SessaoService sessao;

    /** Exige usuário logado com um dos perfis informados e o devolve. */
    public UsuarioLogado exigirPerfil(Perfil... permitidos) {
        UsuarioLogado usuario = sessao.getUsuario();
        if (!Arrays.asList(permitidos).contains(usuario.perfil())) {
            throw new RegraNegocioException("Acesso negado: seu perfil não permite esta operação.");
        }
        return usuario;
    }
}