package br.com.alrasistemas.backend_mobile_alrasistemas.security;

import java.security.Principal;

public record UsuarioAutenticado(
        Long idFuncionario,
        String idSistema,
        String login,
        Long idAcesso,
        boolean administrador
) implements Principal {

    @Override
    public String getName() {
        return login;
    }
}

