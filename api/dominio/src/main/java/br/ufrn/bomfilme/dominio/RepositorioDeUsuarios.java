package br.ufrn.bomfilme.dominio;

import java.util.Optional;

public interface RepositorioDeUsuarios {

    /**
     * Grava o usuário com o papel {@link Papel#USUARIO}.
     *
     * <p>O e-mail é único no banco: de dois cadastros simultâneos com o mesmo e-mail, o
     * segundo é recusado com {@link ErroDeDominio.Conflito}.
     */
    Usuario criar(String nome, String email, String hashDaSenha);

    /** Busca pelo e-mail já normalizado (sem espaços nas pontas e em minúsculas). */
    Optional<CredencialDoUsuario> credencialPorEmail(String email);

    Optional<Usuario> porId(long id);

    /** Troca o papel do usuário com esse e-mail (já normalizado). Falso se ele não existe. */
    boolean definirPapel(String email, Papel papel);
}
