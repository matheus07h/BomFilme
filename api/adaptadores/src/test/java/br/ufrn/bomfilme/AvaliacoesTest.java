package br.ufrn.bomfilme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;

import br.ufrn.bomfilme.dominio.Assento;
import br.ufrn.bomfilme.dominio.Compra;
import br.ufrn.bomfilme.dominio.Filme;
import br.ufrn.bomfilme.dominio.RepositorioDeCompras;
import br.ufrn.bomfilme.dominio.Sala;
import br.ufrn.bomfilme.dominio.Sessao;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Testes de ponta a ponta da consulta e da publicação de avaliações (issue #16). */
@QuarkusTest
class AvaliacoesTest {

    private static final AtomicInteger NUMERO_DO_ASSENTO = new AtomicInteger();

    @Inject
    Fixtures dados;

    @Inject
    Sessoes sessoes;

    @Inject
    RepositorioDeCompras compras;

    private enum Desfecho { CONFIRMADA, RECUSADA, PENDENTE }

    private Sessao sessaoDo(Filme filme, OffsetDateTime inicio) {
        return dados.sessao(dados.sala(), filme, inicio);
    }

    private OffsetDateTime haHoras(int horas) {
        return OffsetDateTime.now().minusHours(horas);
    }

    private void comprar(Sessoes.Conta conta, Sessao sessao, Desfecho desfecho) {
        Sala sala = new Sala(sessao.salaId(), null, null, null);
        Assento assento = dados.assento(sala, "A", NUMERO_DO_ASSENTO.incrementAndGet());
        Compra compra = compras.reservar(conta.id(), sessao.id(), assento.id(), UUID.randomUUID(), 2_500);
        switch (desfecho) {
            case CONFIRMADA -> compras.confirmar(compra.id());
            case RECUSADA -> compras.recusar(compra.id());
            case PENDENTE -> {
            }
        }
    }

    private Sessoes.Conta espectadorDe(Filme filme) {
        Sessoes.Conta conta = sessoes.contaNova();
        comprar(conta, sessaoDo(filme, haHoras(3)), Desfecho.CONFIRMADA);
        return conta;
    }

    private ValidatableResponse publicar(String bearer, long filmeId, Object corpo) {
        var requisicao = given().contentType(ContentType.JSON).body(corpo);
        if (bearer != null) {
            requisicao.header("Authorization", bearer);
        }
        return requisicao.when().post("/filmes/" + filmeId + "/avaliacoes").then();
    }

    private ValidatableResponse publicar(Sessoes.Conta conta, long filmeId, int nota, String texto) {
        return publicar(conta.bearer(), filmeId, Map.of("nota", nota, "texto", texto));
    }

    private ValidatableResponse listar(long filmeId) {
        return given().when().get("/filmes/" + filmeId + "/avaliacoes").then();
    }

    @Test
    void quemAssistiuPublicaEQualquerUmConsultaSemLogin() {
        Filme filme = dados.filme();
        Sessoes.Conta conta = espectadorDe(filme);

        publicar(conta, filme.id(), 4, "  Ótima fotografia.  ")
                .statusCode(201)
                .body("filmeId", is(filme.id().intValue()))
                .body("autor", is("Usuário de teste"))
                .body("nota", is(4))
                .body("texto", is("Ótima fotografia."))
                .body("$", not(hasKey("email")))
                .body("$", not(hasKey("usuarioId")));

        listar(filme.id())
                .statusCode(200)
                .body("total", is(1))
                .body("media", is(4.0f))
                .body("itens.texto", contains("Ótima fotografia."))
                .body("itens[0]", not(hasKey("email")));
    }

    @Test
    void publicarAtualizaANotaDoSistemaNoDetalheDoFilmeMesmoComODetalheEmCache() {
        Filme filme = dados.filme();
        given().when().get("/filmes/" + filme.id())
                .then().statusCode(200)
                .body("notaMediaSistema", nullValue());

        publicar(espectadorDe(filme), filme.id(), 5, "primeira").statusCode(201);
        given().when().get("/filmes/" + filme.id())
                .then().statusCode(200)
                .body("notaMediaSistema", is(5.0f));

        publicar(espectadorDe(filme), filme.id(), 4, "segunda").statusCode(201);
        publicar(espectadorDe(filme), filme.id(), 4, "terceira").statusCode(201);
        given().when().get("/filmes/" + filme.id())
                .then().statusCode(200)
                .body("notaMediaSistema", is(4.3f));
        listar(filme.id()).body("media", is(4.3f));
    }

    @Test
    void adminEditaApenasOTextoDaAvaliacaoDoFilme() {
        Filme filme = dados.filme();
        Filme outroFilme = dados.filme();
        var original = publicar(espectadorDe(filme), filme.id(), 4, "Texto original")
                .statusCode(201).extract().jsonPath();
        int avaliacaoId = original.getInt("id");
        String admin = sessoes.bearerDeAdmin();

        given().header("Authorization", admin).contentType(ContentType.JSON)
                .body(Map.of("texto", "  Texto moderado  "))
                .when().put("/filmes/{id}/avaliacoes/{avaliacaoId}", outroFilme.id(), avaliacaoId)
                .then().statusCode(404).contentType("application/problem+json");

        given().header("Authorization", admin).contentType(ContentType.JSON)
                .body(Map.of("texto", "   "))
                .when().put("/filmes/{id}/avaliacoes/{avaliacaoId}", filme.id(), avaliacaoId)
                .then().statusCode(400);

        given().header("Authorization", admin).contentType(ContentType.JSON)
                .body(Map.of("texto", "  Texto moderado  "))
                .when().put("/filmes/{id}/avaliacoes/{avaliacaoId}", filme.id(), avaliacaoId)
                .then().statusCode(200)
                .body("id", is(avaliacaoId))
                .body("nota", is(4))
                .body("autor", is(original.getString("autor")))
                .body("criadoEm", is(original.getString("criadoEm")))
                .body("texto", is("Texto moderado"));

        listar(filme.id()).statusCode(200)
                .body("itens.texto", contains("Texto moderado"))
                .body("media", is(4.0f));
    }

    @Test
    void adminRemoveAvaliacaoERecalculaAMediaMesmoComODetalheEmCache() {
        Filme filme = dados.filme();
        int primeira = publicar(espectadorDe(filme), filme.id(), 5, "primeira")
                .statusCode(201).extract().path("id");
        int segunda = publicar(espectadorDe(filme), filme.id(), 3, "segunda")
                .statusCode(201).extract().path("id");
        String admin = sessoes.bearerDeAdmin();
        String detalhe = "/filmes/" + filme.id();
        String rota = detalhe + "/avaliacoes/{avaliacaoId}";

        given().when().get(detalhe).then().statusCode(200).body("notaMediaSistema", is(4.0f));

        given().header("Authorization", admin).when().delete(rota, segunda).then().statusCode(204);
        given().when().get(detalhe).then().statusCode(200).body("notaMediaSistema", is(5.0f));
        listar(filme.id()).body("itens.texto", contains("primeira")).body("media", is(5.0f));

        given().header("Authorization", admin).when().delete(rota, primeira).then().statusCode(204);
        given().when().get(detalhe).then().statusCode(200).body("notaMediaSistema", nullValue());
        listar(filme.id()).body("itens", empty()).body("media", nullValue());

        given().header("Authorization", admin).when().delete(rota, primeira)
                .then().statusCode(404).contentType("application/problem+json");
    }

    @Test
    void filmeSemAvaliacoesDevolvePaginaVaziaSemMedia() {
        Filme filme = dados.filme();

        listar(filme.id())
                .statusCode(200)
                .body("itens", empty())
                .body("total", is(0))
                .body("media", nullValue());
    }

    @Test
    void listaDaMaisRecenteParaAMaisAntigaComAMediaDeTodas() {
        Filme filme = dados.filme();
        publicar(espectadorDe(filme), filme.id(), 5, "primeira").statusCode(201);
        publicar(espectadorDe(filme), filme.id(), 4, "segunda").statusCode(201);
        publicar(espectadorDe(filme), filme.id(), 4, "terceira").statusCode(201);

        listar(filme.id())
                .statusCode(200)
                .body("total", is(3))
                .body("media", is(4.3f))
                .body("itens.texto", contains("terceira", "segunda", "primeira"));

        given().queryParam("tamanho", 2).queryParam("pagina", 1)
                .when().get("/filmes/" + filme.id() + "/avaliacoes")
                .then().statusCode(200)
                .body("itens.texto", contains("primeira"))
                .body("totalPaginas", is(2));
    }

    @Test
    void filmeInexistenteDevolve404NaConsultaENaPublicacao() {
        listar(999_999_999L).statusCode(404);
        publicar(sessoes.contaNova(), 999_999_999L, 5, "texto").statusCode(404);
    }

    @Test
    void publicarSemTokenDevolve401() {
        Filme filme = dados.filme();

        publicar(null, filme.id(), Map.of("nota", 5, "texto", "texto")).statusCode(401);
    }

    @Test
    void publicarSemCompraDevolve422() {
        Filme filme = dados.filme();

        publicar(sessoes.contaNova(), filme.id(), 5, "texto").statusCode(422);
    }

    @Test
    void compraRecusadaOuPendenteNaoComprovaODireitoDeAvaliar() {
        Filme filme = dados.filme();
        Sessoes.Conta recusada = sessoes.contaNova();
        comprar(recusada, sessaoDo(filme, haHoras(3)), Desfecho.RECUSADA);
        Sessoes.Conta pendente = sessoes.contaNova();
        comprar(pendente, sessaoDo(filme, haHoras(3)), Desfecho.PENDENTE);

        publicar(recusada, filme.id(), 5, "texto").statusCode(422);
        publicar(pendente, filme.id(), 5, "texto").statusCode(422);
    }

    @Test
    void ingressoDeOutroFilmeNaoComprovaODireitoDeAvaliar() {
        Filme assistido = dados.filme();
        Filme outro = dados.filme();
        Sessoes.Conta conta = espectadorDe(assistido);

        publicar(conta, outro.id(), 5, "texto").statusCode(422);
    }

    @Test
    void ingressoDeSessaoQueAindaNaoComecouNaoComprovaODireitoDeAvaliar() {
        Filme filme = dados.filme();
        Sessoes.Conta conta = sessoes.contaNova();
        comprar(conta, sessaoDo(filme, OffsetDateTime.now().plusDays(1)), Desfecho.CONFIRMADA);

        publicar(conta, filme.id(), 5, "texto").statusCode(422);

        comprar(conta, sessaoDo(filme, haHoras(1)), Desfecho.CONFIRMADA);

        publicar(conta, filme.id(), 5, "texto").statusCode(201);
    }

    @Test
    void segundaAvaliacaoDoMesmoUsuarioParaOMesmoFilmeDevolve409() {
        Filme filme = dados.filme();
        Sessoes.Conta conta = espectadorDe(filme);

        publicar(conta, filme.id(), 5, "primeira").statusCode(201);
        publicar(conta, filme.id(), 2, "mudei de ideia").statusCode(409);

        listar(filme.id()).body("total", is(1));
    }

    @Test
    void notaForaDaEscalaOuTextoInvalidoDevolve400() {
        Filme filme = dados.filme();
        Sessoes.Conta conta = espectadorDe(filme);

        publicar(conta, filme.id(), 0, "texto").statusCode(400);
        publicar(conta, filme.id(), 6, "texto").statusCode(400);
        publicar(conta, filme.id(), 5, "   ").statusCode(400);
        publicar(conta, filme.id(), 5, "a".repeat(2_001)).statusCode(400);
        publicar(conta.bearer(), filme.id(), Map.of("texto", "sem nota")).statusCode(400);
    }

    @Test
    void paginacaoInvalidaNaConsultaDevolve400() {
        Filme filme = dados.filme();

        given().queryParam("tamanho", 101)
                .when().get("/filmes/" + filme.id() + "/avaliacoes")
                .then().statusCode(400);
    }
}
