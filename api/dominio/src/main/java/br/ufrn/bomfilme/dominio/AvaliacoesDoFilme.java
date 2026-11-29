package br.ufrn.bomfilme.dominio;

/** Uma página das avaliações de um filme e a média das notas de todas elas. */
public record AvaliacoesDoFilme(Pagina<Avaliacao> pagina, Double media) {
}
