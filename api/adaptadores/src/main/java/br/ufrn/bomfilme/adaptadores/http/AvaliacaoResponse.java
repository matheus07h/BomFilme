package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.dominio.Avaliacao;
import java.time.OffsetDateTime;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/** A avaliação como o público a vê: o autor aparece só pelo nome, sem e-mail nem id. */
public record AvaliacaoResponse(
        Long id,
        Long filmeId,
        @Schema(description = "Nome de quem escreveu a avaliação")
        String autor,
        int nota,
        String texto,
        OffsetDateTime criadoEm) {

    static AvaliacaoResponse de(Avaliacao avaliacao) {
        return new AvaliacaoResponse(avaliacao.id(), avaliacao.filmeId(), avaliacao.autor(),
                avaliacao.nota(), avaliacao.texto(), avaliacao.criadoEm());
    }
}
