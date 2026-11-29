package br.ufrn.bomfilme.dominio;

/**
 * O papel de um usuário no sistema. Vai no token de acesso.
 *
 * <p>Todo cadastro nasce {@link #USUARIO}: compra ingresso e consulta as próprias compras.
 * {@link #ADMIN} gerencia o catálogo (redes, cinemas, salas, assentos, sessões e filmes). O
 * primeiro administrador é promovido na subida da API pela configuração
 * {@code bomfilme.admin.email} (issue #17).
 */
public enum Papel {
    USUARIO,
    ADMIN
}
