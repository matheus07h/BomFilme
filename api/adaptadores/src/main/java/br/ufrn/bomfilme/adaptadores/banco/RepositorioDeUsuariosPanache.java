package br.ufrn.bomfilme.adaptadores.banco;

import br.ufrn.bomfilme.dominio.CredencialDoUsuario;
import br.ufrn.bomfilme.dominio.Papel;
import br.ufrn.bomfilme.dominio.RepositorioDeUsuarios;
import br.ufrn.bomfilme.dominio.Usuario;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.Optional;

@ApplicationScoped
class RepositorioDeUsuariosPanache implements RepositorioDeUsuarios, PanacheRepository<UsuarioEntidade> {

    @Override
    @Transactional
    public Usuario criar(String nome, String email, String hashDaSenha) {
        UsuarioEntidade entidade = new UsuarioEntidade(nome, email, hashDaSenha);
        ViolacoesDoBanco.gravando(() -> persistAndFlush(entidade));
        return entidade.paraDominio();
    }

    /**
     * Transacional para ler sempre o banco: fora de transação, a sessão de quem chamou pode
     * devolver uma cópia já carregada do usuário, com o papel de antes de uma promoção, e o
     * token sairia com o papel antigo.
     */
    @Override
    @Transactional
    public Optional<CredencialDoUsuario> credencialPorEmail(String email) {
        return find("email", email).firstResultOptional().map(UsuarioEntidade::paraCredencial);
    }

    @Override
    public Optional<Usuario> porId(long id) {
        return findByIdOptional(id).map(UsuarioEntidade::paraDominio);
    }

    @Override
    @Transactional
    public boolean definirPapel(String email, Papel papel) {
        return update("papel = ?1 where email = ?2", papel, email) == 1;
    }
}
