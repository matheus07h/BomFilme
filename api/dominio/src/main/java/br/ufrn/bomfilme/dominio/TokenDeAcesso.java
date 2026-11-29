package br.ufrn.bomfilme.dominio;

import java.time.OffsetDateTime;

/** Token assinado que o cliente manda no cabeçalho {@code Authorization: Bearer}. */
public record TokenDeAcesso(String token, OffsetDateTime expiraEm) {
}
