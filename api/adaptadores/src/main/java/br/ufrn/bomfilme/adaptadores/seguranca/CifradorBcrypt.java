package br.ufrn.bomfilme.adaptadores.seguranca;

import br.ufrn.bomfilme.dominio.CifradorDeSenhas;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Hash de senha com bcrypt. O sal é aleatório e vai dentro do próprio hash, então dois
 * cadastros com a mesma senha gravam hashes diferentes.
 */
@ApplicationScoped
class CifradorBcrypt implements CifradorDeSenhas {

    /** Custo do bcrypt: cada unidade a mais dobra o tempo de cada hash. */
    private static final int CUSTO = 10;

    @Override
    public String cifrar(String senha) {
        return BcryptUtil.bcryptHash(senha, CUSTO);
    }

    @Override
    public boolean confere(String senha, String hash) {
        return BcryptUtil.matches(senha, hash);
    }
}
