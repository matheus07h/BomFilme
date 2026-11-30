package br.ufrn.bomfilme.adaptadores.http;

/**
 * Nomes dos papéis como as anotações de segurança precisam: constantes de texto.
 *
 * <p>Correspondem a {@code dominio.Papel}, que é o que vai no token (claim {@code groups}).
 */
public final class Papeis {

    public static final String ADMIN = "ADMIN";

    private Papeis() {
    }
}
