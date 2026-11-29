package br.ufrn.bomfilme.dominio;

/** Porta das avaliações de filmes. */
public interface RepositorioDeAvaliacoes {

    Avaliacao publicar(long filmeId, long usuarioId, int nota, String texto);

    boolean existe(long filmeId, long usuarioId);

    AvaliacoesDoFilme doFilme(long filmeId, int pagina, int tamanho);
}
