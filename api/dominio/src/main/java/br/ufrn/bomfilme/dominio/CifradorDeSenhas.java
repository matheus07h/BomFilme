package br.ufrn.bomfilme.dominio;

/**
 * Porta para transformar a senha num hash e conferir uma senha contra ele.
 *
 * <p>O algoritmo é escolha do adaptador. O domínio só exige que o hash seja de mão única e
 * que dois hashes da mesma senha possam ser diferentes.
 */
public interface CifradorDeSenhas {

    String cifrar(String senha);

    boolean confere(String senha, String hash);
}
