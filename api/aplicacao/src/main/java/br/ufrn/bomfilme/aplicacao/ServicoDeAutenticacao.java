package br.ufrn.bomfilme.aplicacao;

import br.ufrn.bomfilme.dominio.CifradorDeSenhas;
import br.ufrn.bomfilme.dominio.CredencialDoUsuario;
import br.ufrn.bomfilme.dominio.EmissorDeTokens;
import br.ufrn.bomfilme.dominio.ErroDeDominio;
import br.ufrn.bomfilme.dominio.RepositorioDeUsuarios;
import br.ufrn.bomfilme.dominio.TokenDeAcesso;
import br.ufrn.bomfilme.dominio.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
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

    public Usuario cadastrar(String nome, String email, String senha) {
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
