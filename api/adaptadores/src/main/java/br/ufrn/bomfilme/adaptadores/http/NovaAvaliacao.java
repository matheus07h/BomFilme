package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.dominio.Avaliacao;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

public record NovaAvaliacao(
        @Schema(description = "Nota inteira de 1 a 5")
        @NotNull(message = "a nota é obrigatória")
        @Min(value = Avaliacao.NOTA_MINIMA, message = "nota deve ser no mínimo 1")
        @Max(value = Avaliacao.NOTA_MAXIMA, message = "nota deve ser no máximo 5")
        Integer nota,
        @Schema(description = "Opinião sobre o filme, com até 2000 caracteres")
        @NotBlank(message = "o texto é obrigatório")
        @Size(max = Avaliacao.TEXTO_MAXIMO, message = "texto deve ter no máximo 2000 caracteres")
        String texto) {
}
