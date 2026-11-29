package br.ufrn.bomfilme.aplicacao;

import br.ufrn.bomfilme.dominio.CifradorDeSenhas;
import br.ufrn.bomfilme.dominio.CredencialDoUsuario;
import br.ufrn.bomfilme.dominio.EmissorDeTokens;
import br.ufrn.bomfilme.dominio.ErroDeDominio;
import br.ufrn.bomfilme.dominio.Papel;
import br.ufrn.bomfilme.dominio.RepositorioDeUsuarios;
import br.ufrn.bomfilme.dominio.TokenDeAcesso;
import br.ufrn.bomfilme.dominio.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

/** Cadastro e login de usuários (issue #15). */
@ApplicationScoped
public class ServicoDeAutenticacao {

    @Inject
    RepositorioDeUsuarios usuarios;

    @Inject
    CifradorDeSenhas cifrador;

    @Inject
    EmissorDeTokens tokens;

    /**
     * Hash de uma senha que ninguém usa, calculado uma vez.
     *
     * <p>Serve para o login com e-mail desconhecido gastar o mesmo tempo que o login com
     * senha errada: sem isso, a diferença de tempo revelaria quais e-mails estão
     * cadastrados.
     */
    private volatile String hashDeReferencia;

    /** O bcrypt ignora o que passa de 72 bytes: uma senha maior seria cortada sem aviso. */
    static final int LIMITE_DA_SENHA_EM_BYTES = 72;

    public Usuario cadastrar(String nome, String email, String senha) {
        if (senha.getBytes(StandardCharsets.UTF_8).length > LIMITE_DA_SENHA_EM_BYTES) {
            throw new ErroDeDominio.RegraViolada(
                    "a senha deve ter no máximo 72 bytes; letras acentuadas contam como 2");
        }
        String emailNormalizado = normalizar(email);
        if (usuarios.credencialPorEmail(emailNormalizado).isPresent()) {
            throw new ErroDeDominio.Conflito("já existe um usuário com esse e-mail");
        }
        return usuarios.criar(nome.trim(), emailNormalizado, cifrador.cifrar(senha));
    }

    /** Confere e-mail e senha e devolve o token. Qualquer divergência vira a mesma recusa. */
    public TokenDeAcesso entrar(String email, String senha) {
        Optional<CredencialDoUsuario> credencial = usuarios.credencialPorEmail(normalizar(email));
        if (credencial.isEmpty()) {
            cifrador.confere(senha, hashDeReferencia());
            throw new ErroDeDominio.CredenciaisInvalidas();
        }
        if (!cifrador.confere(senha, credencial.get().hashDaSenha())) {
            throw new ErroDeDominio.CredenciaisInvalidas();
        }
        return tokens.emitir(credencial.get().usuario());
    }

    /**
     * Dá o papel {@link Papel#ADMIN} ao usuário com esse e-mail, que precisa já ter se
     * cadastrado. O papel vai no token, então vale a partir do próximo login.
     *
     * @return falso se não existe usuário com esse e-mail
     */
    public boolean promoverAAdmin(String email) {
        return usuarios.definirPapel(normalizar(email), Papel.ADMIN);
    }

    public Usuario porId(long id) {
        return usuarios.porId(id).orElseThrow(() -> new ErroDeDominio.NaoEncontrado(
                "usuário " + id + " não encontrado"));
    }

    private String hashDeReferencia() {
        String hash = hashDeReferencia;
        if (hash == null) {
            hash = cifrador.cifrar("senha-de-referencia-que-ninguem-usa");
            hashDeReferencia = hash;
        }
        return hash;
    }

    private static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
