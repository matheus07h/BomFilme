package br.ufrn.bomfilme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Cadastro, login e rotas protegidas (issue #15). */
@QuarkusTest
class AutenticacaoTest {

    private static final String PROBLEMA = "application/problem+json";

    @Inject
    Sessoes sessoes;

    @Inject
    EntityManager banco;

    @Test
    void cadastroDevolveOUsuarioSemASenha() {
        String email = sessoes.emailNovo();

        cadastrar("Ana", email, "senha-forte-1")
                .statusCode(201)
                .body("id", notNullValue())
                .body("nome", is("Ana"))
                .body("email", is(email))
                .body("papel", is("USUARIO"))
                .body("$", not(hasKey("senha")))
                .body("$", not(hasKey("hashDaSenha")));
    }

    @Test
    void senhaEGuardadaSoComoHash() {
        String email = sessoes.emailNovo();
        cadastrar("Ana", email, "senha-forte-1").statusCode(201);

        String hash = (String) banco
                .createNativeQuery("select senha_hash from usuario where email = :email", String.class)
                .setParameter("email", email)
                .getSingleResult();

        assertNotEquals("senha-forte-1", hash);
        assertTrue(hash.startsWith("$2"), "deveria ser um hash bcrypt: " + hash);
    }

    @Test
    void emailJaCadastradoEhRecusadoMesmoComOutraCaixa() {
        String email = sessoes.emailNovo();
        cadastrar("Ana", email, "senha-forte-1").statusCode(201);

        cadastrar("Outra Ana", email.toUpperCase(), "senha-forte-2")
                .statusCode(409)
                .contentType(PROBLEMA);
    }

    @Test
    void cadastroInvalidoEhRecusado() {
        cadastrar("", "nao-e-email", "curta")
                .statusCode(400)
                .contentType(PROBLEMA)
                .body("violacoes.size()", is(3));
    }

    @Test
    void credenciaisValidasDevolvemTokenQueAbreARotaProtegida() {
        String email = sessoes.emailNovo();
        cadastrar("Ana", email, "senha-forte-1").statusCode(201);

        String token = entrar(email.toUpperCase(), "senha-forte-1")
                .statusCode(200)
                .header("Cache-Control", is("no-store"))
                .header("X-Content-Type-Options", is("nosniff"))
                .body("tipo", is("Bearer"))
                .body("expiraEm", notNullValue())
                .extract().path("token");

        given()
                .header("Authorization", "Bearer " + token)
                .when().get("/auth/eu")
                .then()
                .statusCode(200)
                .header("Cache-Control", is("no-store"))
                .body("email", is(email))
                .body("nome", is("Ana"));
    }

    @Test
    void senhaErradaEhRecusadaCom401() {
        String email = sessoes.emailNovo();
        cadastrar("Ana", email, "senha-forte-1").statusCode(201);

        entrar(email, "senha-errada")
                .statusCode(401)
                .contentType(PROBLEMA)
                .header("WWW-Authenticate", is("Bearer"))
                .body("type", is("urn:bomfilme:erro:nao-autenticado"))
                .body("detail", is("e-mail ou senha inválidos"));
    }

    @Test
    void emailDesconhecidoRecebeAMesmaRespostaQueSenhaErrada() {
        entrar(sessoes.emailNovo(), "qualquer-senha")
                .statusCode(401)
                .contentType(PROBLEMA)
                .body("detail", is("e-mail ou senha inválidos"));
    }

    @Test
    void loginEmBrancoEhRecusadoCom400() {
        entrar("", "")
                .statusCode(400)
                .contentType(PROBLEMA);
    }

    @Test
    void rotaProtegidaSemTokenDevolve401() {
        given()
                .when().get("/auth/eu")
                .then()
                .statusCode(401)
                .contentType(PROBLEMA)
                .header("WWW-Authenticate", is("Bearer"))
                .body("type", is("urn:bomfilme:erro:nao-autenticado"));
    }

    @Test
    void rotaProtegidaComTokenInvalidoDevolve401() {
        given()
                .header("Authorization", "Bearer nao-e-um-jwt")
                .when().get("/auth/eu")
                .then()
                .statusCode(401)
                .contentType(PROBLEMA)
                .body("type", is("urn:bomfilme:erro:nao-autenticado"));
    }

    @Test
    void consultasContinuamAbertasSemToken() {
        given().when().get("/filmes").then().statusCode(200);
        given().when().get("/sessoes").then().statusCode(200);
    }

    @Test
    void compraExigeToken() {
        given()
                .contentType(ContentType.JSON)
                .body(Map.of("assentoId", 1))
                .when().post("/sessoes/{id}/compras", 1)
                .then()
                .statusCode(401)
                .contentType(PROBLEMA);

        given()
                .when().get("/compras/{id}", 1)
                .then()
                .statusCode(401)
                .contentType(PROBLEMA);
    }

    private io.restassured.response.ValidatableResponse cadastrar(String nome, String email, String senha) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("nome", nome, "email", email, "senha", senha))
                .when().post("/auth/cadastro")
                .then();
    }

    @Test
    void senhaAcimaDe72BytesEhRecusadaMesmoComMenosDe72Caracteres() {
        String senha = "ã".repeat(40);   // 40 caracteres, 80 bytes em UTF-8

        cadastrar("Ana", sessoes.emailNovo(), senha)
                .statusCode(400)
                .contentType(PROBLEMA)
                .body("violacoes", org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.containsString("72 bytes")));
    }

    @Test
    void senhaAcentuadaDentroDos72BytesFunciona() {
        String email = sessoes.emailNovo();
        String senha = "ã".repeat(36);   // exatamente 72 bytes

        cadastrar("Ana", email, senha).statusCode(201);
        entrar(email, senha).statusCode(200);
        entrar(email, "ã".repeat(35)).statusCode(401);
    }

    private io.restassured.response.ValidatableResponse entrar(String email, String senha) {
        return given()
                .contentType(ContentType.JSON)
                .body(Map.of("email", email, "senha", senha))
                .when().post("/auth/login")
                .then();
    }
}
