package br.ufrn.bomfilme;

import br.ufrn.bomfilme.aplicacao.ServicoDeAutenticacao;
import br.ufrn.bomfilme.dominio.EmissorDeTokens;
import br.ufrn.bomfilme.dominio.Papel;
import br.ufrn.bomfilme.dominio.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Cadastra usuários de teste e devolve o cabeçalho de autenticação deles. */
@ApplicationScoped
public class Sessoes {

    public static final String SENHA = "senha-de-teste";

    /** Um usuário cadastrado e o valor pronto para o cabeçalho {@code Authorization}. */
    public record Conta(long id, String bearer) {
    }

    @Inject
    ServicoDeAutenticacao autenticacao;

    @Inject
    EmissorDeTokens tokens;

    public String emailNovo() {
        return Fixtures.nomeUnico("usuario").replace(' ', '-') + "@bomfilme.test";
    }

    public Conta contaNova() {
        String email = emailNovo();
        Usuario usuario = autenticacao.cadastrar("Usuário de teste", email, SENHA);
        return new Conta(usuario.id(), "Bearer " + autenticacao.entrar(email, SENHA).token());
    }

    public String bearerDeUsuarioNovo() {
        return contaNova().bearer();
    }

    /**
     * Token de administrador. Ainda não há como promover um usuário pela API (issue #17),
     * então o token é emitido direto com o papel ADMIN.
     */
    public String bearerDeAdmin() {
        String email = emailNovo();
        Usuario usuario = autenticacao.cadastrar("Admin de teste", email, SENHA);
        Usuario admin = new Usuario(usuario.id(), usuario.nome(), usuario.email(), Papel.ADMIN,
                usuario.criadoEm());
        return "Bearer " + tokens.emitir(admin).token();
    }
}
