package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.dominio.AvaliacoesDoFilme;
import br.ufrn.bomfilme.dominio.Pagina;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/** Uma página das avaliações de um filme, com a média das notas de todas as avaliações dele. */
public record AvaliacoesDoFilmeResponse(
        @Schema(description = "Média das notas de todas as avaliações do filme, com uma casa decimal; "
                + "nula quando o filme não tem avaliações", nullable = true)
        Double media,
        List<AvaliacaoResponse> itens,
        int pagina,
        int tamanho,
        @Schema(description = "Total de avaliações do filme")
        long total,
        int totalPaginas) {

    static AvaliacoesDoFilmeResponse de(AvaliacoesDoFilme avaliacoes) {
        Pagina<AvaliacaoResponse> pagina = avaliacoes.pagina().mapear(AvaliacaoResponse::de);
        Double media = avaliacoes.media() == null ? null : Math.round(avaliacoes.media() * 10) / 10.0;
        return new AvaliacoesDoFilmeResponse(media, pagina.itens(), pagina.pagina(), pagina.tamanho(),
                pagina.total(), pagina.totalPaginas());
    }
}
