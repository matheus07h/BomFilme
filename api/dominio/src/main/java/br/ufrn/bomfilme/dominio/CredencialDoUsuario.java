package br.ufrn.bomfilme.dominio;

/**
 * O usuário junto com o hash da senha, para conferir um login.
 *
 * <p>Fica separado de {@link Usuario} para o hash não vazar por engano numa resposta: só o
 * caso de uso de autenticação recebe este registro.
 */
public record CredencialDoUsuario(Usuario usuario, String hashDaSenha) {

    @Override
    public String toString() {
        return "CredencialDoUsuario[usuario=" + usuario + ", hashDaSenha=***]";
    }
}
