package br.ufrn.bomfilme.adaptadores.banco;

import br.ufrn.bomfilme.adaptadores.banco.RepositorioDeFilmesPanache.DetalheDeFilmeAlterado;
import br.ufrn.bomfilme.dominio.Avaliacao;
import br.ufrn.bomfilme.dominio.AvaliacoesDoFilme;
import br.ufrn.bomfilme.dominio.ErroDeDominio;
import br.ufrn.bomfilme.dominio.Pagina;
import br.ufrn.bomfilme.dominio.RepositorioDeAvaliacoes;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
class RepositorioDeAvaliacoesPanache implements RepositorioDeAvaliacoes, PanacheRepository<AvaliacaoEntidade> {

    @Inject
    Event<DetalheDeFilmeAlterado> eventosDeFilme;

    @Override
    @Transactional
    public Avaliacao publicar(long filmeId, long usuarioId, int nota, String texto) {
        var em = getEntityManager();
        FilmeEntidade filme = bloquearFilme(filmeId);
        AvaliacaoEntidade avaliacao = new AvaliacaoEntidade(
                filmeId, em.find(UsuarioEntidade.class, usuarioId), nota, texto);
        ViolacoesDoBanco.gravando(() -> {
            em.persist(avaliacao);
            em.flush();
            em.refresh(avaliacao);
        });
        atualizarMedia(filme);
        return avaliacao.paraDominio();
    }

    @Override
    public boolean existe(long filmeId, long usuarioId) {
        return count("filmeId = ?1 and usuario.id = ?2", filmeId, usuarioId) > 0;
    }

    @Override
    @Transactional
    public AvaliacoesDoFilme doFilme(long filmeId, int pagina, int tamanho) {
        var em = getEntityManager();
        Object[] resumo = em.createQuery(
                        "select count(a), avg(a.nota) from AvaliacaoEntidade a where a.filmeId = :filme",
                        Object[].class)
                .setParameter("filme", filmeId)
                .getSingleResult();
        long total = (Long) resumo[0];
        Double media = (Double) resumo[1];

        List<Avaliacao> itens = em.createQuery(
                        "from AvaliacaoEntidade a join fetch a.usuario where a.filmeId = :filme "
                                + "order by a.criadoEm desc, a.id desc",
                        AvaliacaoEntidade.class)
                .setParameter("filme", filmeId)
                .setFirstResult(pagina * tamanho)
                .setMaxResults(tamanho)
                .getResultStream()
                .map(AvaliacaoEntidade::paraDominio)
                .toList();

        return new AvaliacoesDoFilme(Pagina.de(itens, pagina, tamanho, total), media);
    }

    @Override
    @Transactional
    public Avaliacao editarTexto(long filmeId, long avaliacaoId, String texto) {
        bloquearFilme(filmeId);
        AvaliacaoEntidade avaliacao = buscarAvaliacao(filmeId, avaliacaoId);
        avaliacao.texto = texto;
        return avaliacao.paraDominio();
    }

    @Override
    @Transactional
    public void remover(long filmeId, long avaliacaoId) {
        FilmeEntidade filme = bloquearFilme(filmeId);
        delete(buscarAvaliacao(filmeId, avaliacaoId));
        atualizarMedia(filme);
    }

    private FilmeEntidade bloquearFilme(long filmeId) {
        FilmeEntidade filme = getEntityManager().find(FilmeEntidade.class, filmeId, LockModeType.PESSIMISTIC_WRITE);
        if (filme == null) {
            throw ErroDeDominio.NaoEncontrado.de("filme", filmeId);
        }
        return filme;
    }

    private AvaliacaoEntidade buscarAvaliacao(long filmeId, long avaliacaoId) {
        return find("from AvaliacaoEntidade a join fetch a.usuario where a.filmeId = ?1 and a.id = ?2",
                filmeId, avaliacaoId).firstResultOptional()
                .orElseThrow(() -> ErroDeDominio.NaoEncontrado.de("avaliação", avaliacaoId));
    }

    private void atualizarMedia(FilmeEntidade filme) {
        filme.notaMediaSistema = AvaliacoesDoFilme.arredondar(getEntityManager().createQuery(
                        "select avg(a.nota) from AvaliacaoEntidade a where a.filmeId = :filme", Double.class)
                .setParameter("filme", filme.id)
                .getSingleResult());
        eventosDeFilme.fire(new DetalheDeFilmeAlterado(filme.id));
    }
}
