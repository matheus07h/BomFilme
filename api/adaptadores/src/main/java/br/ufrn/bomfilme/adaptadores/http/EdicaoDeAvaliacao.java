package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.dominio.Avaliacao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

public record EdicaoDeAvaliacao(
        @Schema(description = "Novo texto da avaliação, com até 2000 caracteres")
        @NotBlank(message = "o texto é obrigatório")
        @Size(max = Avaliacao.TEXTO_MAXIMO, message = "texto deve ter no máximo 2000 caracteres")
        String texto) {
}
