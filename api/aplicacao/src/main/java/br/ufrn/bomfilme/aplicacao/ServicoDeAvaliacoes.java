package br.ufrn.bomfilme.aplicacao;

import br.ufrn.bomfilme.dominio.Avaliacao;
import br.ufrn.bomfilme.dominio.AvaliacoesDoFilme;
import br.ufrn.bomfilme.dominio.ErroDeDominio;
import br.ufrn.bomfilme.dominio.RepositorioDeAvaliacoes;
import br.ufrn.bomfilme.dominio.RepositorioDeCompras;
import br.ufrn.bomfilme.dominio.RepositorioDeFilmes;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.time.OffsetDateTime;

/**
 * Consulta e publicação de avaliações de filmes (issue #16). Só avalia quem tem ingresso de
 * uma sessão do filme que já começou, e cada usuário avalia um filme uma vez.
 */
@ApplicationScoped
public class ServicoDeAvaliacoes {

    @Inject
    RepositorioDeAvaliacoes avaliacoes;

    @Inject
    RepositorioDeCompras compras;

    @Inject
    RepositorioDeFilmes filmes;

    public AvaliacoesDoFilme doFilme(long filmeId, int pagina, int tamanho) {
        garantirQueOFilmeExiste(filmeId);
        return avaliacoes.doFilme(filmeId, pagina, tamanho);
    }

    public Avaliacao publicar(long usuarioId, long filmeId, int nota, String texto) {
        garantirQueOFilmeExiste(filmeId);
        if (!compras.temIngressoDeSessaoIniciada(usuarioId, filmeId, OffsetDateTime.now())) {
            throw new ErroDeDominio.RegraViolada(
                    "só avalia o filme quem tem ingresso de uma sessão dele que já começou");
        }
        if (avaliacoes.existe(filmeId, usuarioId)) {
            throw new ErroDeDominio.Conflito("você já avaliou o filme " + filmeId);
        }
        return avaliacoes.publicar(filmeId, usuarioId, nota, texto.strip());
    }

    public Avaliacao editarTexto(long filmeId, long avaliacaoId, String texto) {
        return avaliacoes.editarTexto(filmeId, avaliacaoId, texto.strip());
    }

    public void remover(long filmeId, long avaliacaoId) {
        avaliacoes.remover(filmeId, avaliacaoId);
    }

    private void garantirQueOFilmeExiste(long filmeId) {
        if (filmes.porId(filmeId).isEmpty()) {
            throw ErroDeDominio.NaoEncontrado.de("filme", filmeId);
        }
    }
}
