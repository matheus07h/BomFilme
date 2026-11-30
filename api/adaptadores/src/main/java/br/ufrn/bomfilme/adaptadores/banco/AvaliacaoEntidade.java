package br.ufrn.bomfilme.adaptadores.banco;

import br.ufrn.bomfilme.dominio.Avaliacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "avaliacao")
class AvaliacaoEntidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "filme_id", nullable = false, updatable = false)
    Long filmeId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, updatable = false)
    UsuarioEntidade usuario;

    @Column(nullable = false)
    short nota;

    @Column(nullable = false, length = Avaliacao.TEXTO_MAXIMO)
    String texto;

    @Generated
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    OffsetDateTime criadoEm;

    AvaliacaoEntidade() {
    }

    AvaliacaoEntidade(long filmeId, UsuarioEntidade usuario, int nota, String texto) {
        this.filmeId = filmeId;
        this.usuario = usuario;
        this.nota = (short) nota;
        this.texto = texto;
    }

    Avaliacao paraDominio() {
        return new Avaliacao(id, filmeId, usuario.id, usuario.nome, nota, texto, criadoEm);
    }
}
