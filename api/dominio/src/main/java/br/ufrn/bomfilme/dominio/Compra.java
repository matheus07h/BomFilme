package br.ufrn.bomfilme.dominio;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * A compra de um assento numa sessão, com o valor cobrado em centavos de real.
 *
 * <p>{@code usuarioId} é o titular: só ele consulta a compra e o ingresso. {@code reservaId}
 * é a reserva que segura o assento enquanto o pagamento não é decidido.
 */
public record Compra(Long id, Long usuarioId, Long sessaoId, Long assentoId, UUID reservaId, Long valorCentavos,
                     StatusDaCompra status, OffsetDateTime criadoEm) {

    public boolean pertenceA(long usuario) {
        return usuarioId != null && usuarioId == usuario;
    }

    public boolean pendente() {
        return status == StatusDaCompra.PENDENTE;
    }
}
