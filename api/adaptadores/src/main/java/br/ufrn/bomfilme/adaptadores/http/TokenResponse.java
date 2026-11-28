package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.dominio.TokenDeAcesso;
import java.time.OffsetDateTime;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

public record TokenResponse(
        @Schema(description = "JWT a mandar no cabeçalho Authorization: Bearer <token>")
        String token,
        @Schema(description = "Sempre Bearer")
        String tipo,
        OffsetDateTime expiraEm) {

    static TokenResponse de(TokenDeAcesso token) {
        return new TokenResponse(token.token(), "Bearer", token.expiraEm());
    }
}
