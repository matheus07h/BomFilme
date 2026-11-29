package br.ufrn.bomfilme.adaptadores.banco;

import br.ufrn.bomfilme.dominio.CredencialDoUsuario;
import br.ufrn.bomfilme.dominio.Papel;
import br.ufrn.bomfilme.dominio.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "usuario")
class UsuarioEntidade {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 120)
    String nome;

    @Column(nullable = false, length = 254)
    String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    Papel papel;

    @Generated
    @Column(name = "criado_em", nullable = false, insertable = false, updatable = false)
    OffsetDateTime criadoEm;

    UsuarioEntidade() {
    }

    UsuarioEntidade(String nome, String email, String senhaHash) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.papel = Papel.USUARIO;
    }

    Usuario paraDominio() {
        return new Usuario(id, nome, email, papel, criadoEm);
    }

    CredencialDoUsuario paraCredencial() {
        return new CredencialDoUsuario(paraDominio(), senhaHash);
    }
}
