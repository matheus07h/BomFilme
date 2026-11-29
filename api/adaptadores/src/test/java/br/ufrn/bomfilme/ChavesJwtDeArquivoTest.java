package br.ufrn.bomfilme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

import br.ufrn.bomfilme.aplicacao.ServicoDeAutenticacao;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Sobe a API com as chaves do JWT lidas de arquivos PEM, como em produção.
 *
 * <p>Os outros testes usam as chaves que o Quarkus gera sozinho em modo de teste; este
 * garante que a configuração por arquivo, a que o docker-compose e a publicação usam,
 * também assina e confere. As chaves de {@code chaves-jwt-teste/} servem só aqui.
 */
@QuarkusTest
@TestProfile(ChavesJwtDeArquivoTest.ChavesDeArquivo.class)
class ChavesJwtDeArquivoTest {

    public static class ChavesDeArquivo implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "smallrye.jwt.sign.key.location", "chaves-jwt-teste/privada.pem",
                    "mp.jwt.verify.publickey.location", "chaves-jwt-teste/publica.pem");
        }
    }

    @Inject
    Sessoes sessoes;

    @Inject
    ServicoDeAutenticacao autenticacao;

    @Test
    void tokenAssinadoComAChaveDoArquivoAbreARotaProtegida() {
        String email = sessoes.emailNovo();
        autenticacao.cadastrar("Ana", email, Sessoes.SENHA);
        String token = autenticacao.entrar(email, Sessoes.SENHA).token();

        given()
                .header("Authorization", "Bearer " + token)
                .when().get("/auth/eu")
                .then()
                .statusCode(200)
                .body("email", is(email));
    }
}
