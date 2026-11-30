package br.ufrn.bomfilme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.oneOf;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.ufrn.bomfilme.aplicacao.ServicoDeAutenticacao;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Permissões por papel (issue #17): o catálogo só muda com ADMIN, e o USUARIO compra e
 * consulta.
 *
 * <p>As rotas usam ids que não existem de propósito. A permissão é conferida antes da regra
 * da rota, então sem login a resposta é 401 e como usuário comum é 403; como admin, a rota
 * chega a rodar e responde o erro dela própria (404, 400...), nunca 401 nem 403.
 */
@QuarkusTest
class PermissoesTest {

    private static final String PROBLEMA = "application/problem+json";
    private static final long INEXISTENTE = 999_999_999L;

    @Inject
    Sessoes sessoes;

    @Inject
    ServicoDeAutenticacao autenticacao;

    static Stream<Arguments> rotasDeAdmin() {
        Map<String, Object> rede = Map.of("nome", "Rede qualquer");
        Map<String, Object> cinema = Map.of("redeId", INEXISTENTE, "nome", "Cine", "cidade", "Natal", "uf", "RN");
        Map<String, Object> sala = Map.of("cinemaId", INEXISTENTE, "nome", "Sala 1");
        Map<String, Object> assento = Map.of("fileira", "A", "numero", 1);
        Map<String, Object> sessao = Map.of("salaId", INEXISTENTE, "filmeId", INEXISTENTE,
                "inicio", "2030-01-01T19:00:00-03:00");
        String rotaAvaliacao = "/filmes/" + INEXISTENTE + "/avaliacoes/" + INEXISTENTE;
        return Stream.of(
                Arguments.of("POST", "/redes", rede),
                Arguments.of("PUT", "/redes/" + INEXISTENTE, rede),
                Arguments.of("DELETE", "/redes/" + INEXISTENTE, null),
                Arguments.of("POST", "/cinemas", cinema),
                Arguments.of("PUT", "/cinemas/" + INEXISTENTE, cinema),
                Arguments.of("DELETE", "/cinemas/" + INEXISTENTE, null),
                Arguments.of("POST", "/salas", sala),
                Arguments.of("PUT", "/salas/" + INEXISTENTE, sala),
                Arguments.of("DELETE", "/salas/" + INEXISTENTE, null),
                Arguments.of("POST", "/salas/" + INEXISTENTE + "/assentos", assento),
                Arguments.of("PUT", "/salas/" + INEXISTENTE + "/assentos/" + INEXISTENTE, assento),
                Arguments.of("DELETE", "/salas/" + INEXISTENTE + "/assentos/" + INEXISTENTE, null),
                Arguments.of("POST", "/sessoes", sessao),
                Arguments.of("PUT", "/sessoes/" + INEXISTENTE, sessao),
                Arguments.of("DELETE", "/sessoes/" + INEXISTENTE, null),
                Arguments.of("POST", "/sessoes/" + INEXISTENTE + "/assentos/" + INEXISTENTE, null),
                Arguments.of("POST", "/filmes/importar-basico/" + INEXISTENTE, null),
                Arguments.of("POST", "/filmes/importar-completo/" + INEXISTENTE, null),
                Arguments.of("POST", "/filmes/sincronizar-populares?pagina=0", null),
                Arguments.of("DELETE", "/filmes/" + INEXISTENTE, null),
                Arguments.of("PUT", rotaAvaliacao, Map.of("texto", "Texto moderado")),
                Arguments.of("DELETE", rotaAvaliacao, null));
    }

    @ParameterizedTest(name = "{0} {1} sem login dá 401")
    @MethodSource("rotasDeAdmin")
    void rotaDeAdminSemLoginDa401(String metodo, String rota, Map<String, Object> corpo) {
        chamar(given(), metodo, rota, corpo)
                .then()
                .statusCode(401)
                .contentType(PROBLEMA);
    }

    @ParameterizedTest(name = "{0} {1} como usuário comum dá 403")
    @MethodSource("rotasDeAdmin")
    void rotaDeAdminComoUsuarioDa403(String metodo, String rota, Map<String, Object> corpo) {
        chamar(given().header("Authorization", sessoes.bearerDeUsuarioNovo()), metodo, rota, corpo)
                .then()
                .statusCode(403)
                .contentType(PROBLEMA)
                .body("type", is("urn:bomfilme:erro:proibido"));
    }

    @ParameterizedTest(name = "{0} {1} como admin passa da permissão")
    @MethodSource("rotasDeAdmin")
    void rotaDeAdminComoAdminPassaDaPermissao(String metodo, String rota, Map<String, Object> corpo) {
        chamar(given().header("Authorization", sessoes.bearerDeAdmin()), metodo, rota, corpo)
                .then()
                .statusCode(not(oneOf(401, 403)));
    }

    @Test
    void adminCriaRedeDeVerdade() {
        given()
                .header("Authorization", sessoes.bearerDeAdmin())
                .contentType(ContentType.JSON)
                .body(Map.of("nome", Fixtures.nomeUnico("Rede do admin")))
                .when().post("/redes")
                .then()
                .statusCode(201);
    }

    @Test
    void consultasDoCatalogoContinuamAbertas() {
        given().when().get("/redes").then().statusCode(200);
        given().when().get("/cinemas").then().statusCode(200);
        given().when().get("/salas").then().statusCode(200);
        given().when().get("/sessoes").then().statusCode(200);
        given().when().get("/filmes").then().statusCode(200);
        given().when().get("/generos").then().statusCode(200);
    }

    @Test
    void usuarioPromovidoViraAdminNoProximoLogin() {
        String email = sessoes.emailNovo();
        autenticacao.cadastrar("Futuro admin", email, Sessoes.SENHA);
        String tokenAntigo = "Bearer " + autenticacao.entrar(email, Sessoes.SENHA).token();

        assertTrue(autenticacao.promoverAAdmin(email.toUpperCase()));

        // O papel vai no token: o antigo continua de usuário comum até o próximo login.
        given().header("Authorization", tokenAntigo)
                .when().delete("/redes/{id}", INEXISTENTE)
                .then().statusCode(403);

        String tokenNovo = "Bearer " + autenticacao.entrar(email, Sessoes.SENHA).token();
        given().header("Authorization", tokenNovo)
                .when().get("/auth/eu")
                .then().statusCode(200).body("papel", is("ADMIN"));
        given().header("Authorization", tokenNovo)
                .when().delete("/redes/{id}", INEXISTENTE)
                .then().statusCode(404);
    }

    @Test
    void promoverEmailSemCadastroNaoFazNada() {
        assertFalse(autenticacao.promoverAAdmin(sessoes.emailNovo()));
    }

    private static io.restassured.response.Response chamar(
            RequestSpecification requisicao, String metodo, String rota, Map<String, Object> corpo) {
        if (corpo != null) {
            requisicao = requisicao.contentType(ContentType.JSON).body(corpo);
        }
        return switch (metodo) {
            case "POST" -> requisicao.when().post(rota);
            case "PUT" -> requisicao.when().put(rota);
            case "DELETE" -> requisicao.when().delete(rota);
            default -> throw new IllegalArgumentException(metodo);
        };
    }
}
