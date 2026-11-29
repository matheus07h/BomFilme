package br.ufrn.bomfilme;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;

import br.ufrn.bomfilme.dominio.Cinema;
import br.ufrn.bomfilme.dominio.Filme;
import br.ufrn.bomfilme.dominio.Paginacao;
import br.ufrn.bomfilme.dominio.Sala;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

/**
 * Testes de ponta a ponta da listagem de filmes em cartaz.
 */
@QuarkusTest
class FilmesEmCartazTest {

    @Inject
    Fixtures dados;

    private ValidatableResponse emCartaz(long cinemaId) {
        return given()
                .queryParam("cinemaId", cinemaId)
                .queryParam("tamanho", Paginacao.TAMANHO_MAXIMO)
                .when().get("/filmes/em-cartaz")
                .then().statusCode(200);
    }

    private OffsetDateTime daquiA(int dias) {
        return OffsetDateTime.now().plusDays(dias);
    }

    @Test
    void filmeSemSessaoNaoEstaEmCartaz() {
        Filme semSessao = dados.filme();

        given()
                .queryParam("tamanho", Paginacao.TAMANHO_MAXIMO)
                .when().get("/filmes/em-cartaz")
                .then().statusCode(200)
                .body("itens.id", not(hasItem(semSessao.id().intValue())));
    }

    @Test
    void filmeSoComSessaoPassadaNaoEstaEmCartaz() {
        Sala sala = dados.sala();
        Filme passado = dados.filme();
        dados.sessao(sala, passado, daquiA(-2));

        emCartaz(sala.cinemaId())
                .body("itens", empty())
                .body("total", is(0));
    }

    @Test
    void filmeComVariasSessoesFuturasApareceUmaVez() {
        Sala sala = dados.sala();
        Filme filme = dados.filme();
        dados.sessao(sala, filme, daquiA(1));
        dados.sessao(sala, filme, daquiA(2));
        dados.sessao(dados.salaDoCinema(sala.cinemaId()), filme, daquiA(1));

        emCartaz(sala.cinemaId())
                .body("itens.id", contains(filme.id().intValue()))
                .body("total", is(1));
    }

    @Test
    void filmeComSessaoPassadaEFuturaEstaEmCartaz() {
        Sala sala = dados.sala();
        Filme filme = dados.filme();
        dados.sessao(sala, filme, daquiA(-1));
        dados.sessao(sala, filme, daquiA(1));

        emCartaz(sala.cinemaId())
                .body("itens.id", contains(filme.id().intValue()));
    }

    @Test
    void filtroPorCinemaConsideraSoAsSessoesDele() {
        Sala salaA = dados.sala();
        Sala salaB = dados.sala();
        Filme doCinemaA = dados.filme();
        Filme doCinemaB = dados.filme();
        dados.sessao(salaA, doCinemaA, daquiA(1));
        dados.sessao(salaB, doCinemaB, daquiA(1));

        emCartaz(salaA.cinemaId())
                .body("itens.id", contains(doCinemaA.id().intValue()));
        emCartaz(salaB.cinemaId())
                .body("itens.id", contains(doCinemaB.id().intValue()));
    }

    @Test
    void semFiltroConsideraTodosOsCinemas() {
        Filme doCinemaA = dados.filme();
        Filme doCinemaB = dados.filme();
        dados.sessao(dados.sala(), doCinemaA, daquiA(1));
        dados.sessao(dados.sala(), doCinemaB, daquiA(1));

        given()
                .queryParam("tamanho", Paginacao.TAMANHO_MAXIMO)
                .when().get("/filmes/em-cartaz")
                .then().statusCode(200)
                .body("itens.id", hasItem(doCinemaA.id().intValue()))
                .body("itens.id", hasItem(doCinemaB.id().intValue()));
    }

    @Test
    void ordenaPorPopularidadeDecrescenteComNulosNoFim() {
        Sala sala = dados.sala();
        Filme semPopularidade = dados.filmeComPopularidade(null);
        Filme poucoPopular = dados.filmeComPopularidade(5.0);
        Filme muitoPopular = dados.filmeComPopularidade(50.0);
        dados.sessao(sala, semPopularidade, daquiA(1));
        dados.sessao(sala, poucoPopular, daquiA(2));
        dados.sessao(sala, muitoPopular, daquiA(3));

        emCartaz(sala.cinemaId())
                .body("itens.id", contains(
                        muitoPopular.id().intValue(),
                        poucoPopular.id().intValue(),
                        semPopularidade.id().intValue()));
    }

    @Test
    void paginaOsFilmesEmCartaz() {
        Sala sala = dados.sala();
        Filme primeiro = dados.filmeComPopularidade(30.0);
        Filme segundo = dados.filmeComPopularidade(20.0);
        Filme terceiro = dados.filmeComPopularidade(10.0);
        dados.sessao(sala, primeiro, daquiA(1));
        dados.sessao(sala, segundo, daquiA(2));
        dados.sessao(sala, terceiro, daquiA(3));

        given()
                .queryParam("cinemaId", sala.cinemaId())
                .queryParam("pagina", 1)
                .queryParam("tamanho", 2)
                .when().get("/filmes/em-cartaz")
                .then().statusCode(200)
                .body("itens.id", contains(terceiro.id().intValue()))
                .body("total", is(3))
                .body("totalPaginas", is(2));
    }

    @Test
    void cinemaSemSessoesDevolvePaginaVazia() {
        Cinema cinema = dados.cinema();

        emCartaz(cinema.id())
                .body("itens", empty())
                .body("total", is(0));
    }

    @Test
    void cinemaInexistenteDevolvePaginaVazia() {
        emCartaz(Long.MAX_VALUE)
                .body("itens", empty());
    }

    @Test
    void recusaTamanhoDePaginaAcimaDoMaximo() {
        given()
                .queryParam("tamanho", Paginacao.TAMANHO_MAXIMO + 1)
                .when().get("/filmes/em-cartaz")
                .then().statusCode(400);
    }

    @Test
    void recusaCinemaNaoPositivo() {
        given()
                .queryParam("cinemaId", 0)
                .when().get("/filmes/em-cartaz")
                .then().statusCode(400);
    }
}
