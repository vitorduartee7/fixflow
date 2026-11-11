package com.fixflow.fixflow.service;

import com.fixflow.fixflow.dto.UsuarioLogado;
import com.fixflow.fixflow.exception.RegraNegocioException;
import com.fixflow.fixflow.model.Perfil;
import org.springframework.stereotype.Component;

@Component
public class SessaoService {

    private UsuarioLogado usuario;

    public void iniciar(UsuarioLogado usuario) {
        this.usuario = usuario;
    }

    public void encerrar() {
        this.usuario = null;
    }

    public boolean estaLogado() {
        return usuario != null;
    }

    public UsuarioLogado getUsuario() {
        if (usuario == null) {
            throw new RegraNegocioException("É necessário estar autenticado.");
        }
        return usuario;
    }

    public Perfil getPerfil() {
        return getUsuario().perfil();
    }
}