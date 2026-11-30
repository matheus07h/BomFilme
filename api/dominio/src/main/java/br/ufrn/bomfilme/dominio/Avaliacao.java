package br.ufrn.bomfilme.dominio;

import java.time.OffsetDateTime;

/** A opinião de um usuário sobre um filme, com nota de 1 a 5 e texto. O autor aparece pelo nome. */
public record Avaliacao(Long id, Long filmeId, Long usuarioId, String autor, int nota, String texto,
                        OffsetDateTime criadoEm) {

    public static final int NOTA_MINIMA = 1;
    public static final int NOTA_MAXIMA = 5;
    public static final int TEXTO_MAXIMO = 2_000;
}
