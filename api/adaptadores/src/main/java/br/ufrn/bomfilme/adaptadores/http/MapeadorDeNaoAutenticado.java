package br.ufrn.bomfilme.adaptadores.http;

import io.quarkus.security.AuthenticationFailedException;
import io.quarkus.security.ForbiddenException;
import io.quarkus.security.UnauthorizedException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

/**
 * Responde 401 e 403 em problem details quando a rota exige login e o token falta ou é inválido.
 *
 * <p>Só chega aqui porque a autenticação não é proativa ({@code quarkus.http.auth.proactive=false}):
 * com ela proativa, o 401 sairia da camada HTTP com o corpo vazio, fora do formato de erro da API.
 */
public final class MapeadorDeNaoAutenticado {

    private MapeadorDeNaoAutenticado() {
    }

    @Provider
    public static class SemToken implements ExceptionMapper<UnauthorizedException> {
        @Override
        public Response toResponse(UnauthorizedException excecao) {
            return Problemas.naoAutenticado("é preciso se autenticar para acessar este recurso");
        }
    }

    /** Autenticado, mas sem o papel que a rota exige. */
    @Provider
    public static class SemPermissao implements ExceptionMapper<ForbiddenException> {
        @Override
        public Response toResponse(ForbiddenException excecao) {
            return Problemas.proibido("o usuário não tem permissão para esta operação");
        }
    }

    @Provider
    public static class TokenInvalido implements ExceptionMapper<AuthenticationFailedException> {
        @Override
        public Response toResponse(AuthenticationFailedException excecao) {
            return Problemas.naoAutenticado("token de acesso inválido ou expirado");
        }
    }
}
