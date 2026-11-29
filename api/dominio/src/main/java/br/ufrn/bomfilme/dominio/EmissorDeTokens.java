package br.ufrn.bomfilme.dominio;

/** Porta para emitir o token de acesso de um usuário autenticado. */
public interface EmissorDeTokens {

    TokenDeAcesso emitir(Usuario usuario);
}
