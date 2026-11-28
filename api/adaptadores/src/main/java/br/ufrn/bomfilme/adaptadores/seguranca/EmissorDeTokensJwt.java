package br.ufrn.bomfilme.adaptadores.seguranca;

import br.ufrn.bomfilme.dominio.EmissorDeTokens;
import br.ufrn.bomfilme.dominio.TokenDeAcesso;
import br.ufrn.bomfilme.dominio.Usuario;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Emite o JWT assinado (RS256) que o cliente manda nas rotas protegidas.
 *
 * <p>O {@code sub} é o id do usuário, o {@code upn} é o e-mail e {@code groups} leva o
 * papel, que é o que a autorização por papel da issue #17 vai usar.
 */
@ApplicationScoped
class EmissorDeTokensJwt implements EmissorDeTokens {

    @ConfigProperty(name = "mp.jwt.verify.issuer")
    String emissor;

    @ConfigProperty(name = "bomfilme.auth.validade-token", defaultValue = "PT1H")
    Duration validade;

    @Override
    public TokenDeAcesso emitir(Usuario usuario) {
        Instant expiraEm = Instant.now().plus(validade);
        String token = Jwt.issuer(emissor)
                .subject(usuario.id().toString())
                .upn(usuario.email())
                .groups(Set.of(usuario.papel().name()))
                .claim("nome", usuario.nome())
                .expiresAt(expiraEm)
                .sign();
        return new TokenDeAcesso(token, OffsetDateTime.ofInstant(expiraEm, ZoneOffset.UTC));
    }
}
