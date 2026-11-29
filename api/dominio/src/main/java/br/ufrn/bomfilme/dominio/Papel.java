package br.ufrn.bomfilme.dominio;

/**
 * O papel de um usuário no sistema. Vai no token de acesso.
 *
 * <p>Por enquanto todo cadastro nasce {@link #USUARIO}. As permissões de cada papel são da
 * issue #17.
 */
public enum Papel {
    USUARIO,
    ADMIN
}
