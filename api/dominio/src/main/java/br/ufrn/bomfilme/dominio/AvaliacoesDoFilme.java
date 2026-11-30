package br.ufrn.bomfilme.dominio;

/** Uma página das avaliações de um filme e a média das notas de todas elas, com uma casa decimal. */
public record AvaliacoesDoFilme(Pagina<Avaliacao> pagina, Double media) {

    public AvaliacoesDoFilme {
        media = arredondar(media);
    }

    public static Double arredondar(Double media) {
        return media == null ? null : Math.round(media * 10) / 10.0;
    }
}
