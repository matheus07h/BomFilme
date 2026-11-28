package br.ufrn.bomfilme;

import br.ufrn.bomfilme.aplicacao.ServicoDeAutenticacao;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** Cadastra um usuário de teste e devolve o cabeçalho de autenticação dele. */
@ApplicationScoped
public class Sessoes {

    public static final String SENHA = "senha-de-teste";

    @Inject
    ServicoDeAutenticacao autenticacao;

    public String emailNovo() {
        return Fixtures.nomeUnico("usuario").replace(' ', '-') + "@bomfilme.test";
    }

    /** Valor pronto para o cabeçalho {@code Authorization}. */
    public String bearerDeUsuarioNovo() {
        String email = emailNovo();
        autenticacao.cadastrar("Usuário de teste", email, SENHA);
        return "Bearer " + autenticacao.entrar(email, SENHA).token();
    }
}
