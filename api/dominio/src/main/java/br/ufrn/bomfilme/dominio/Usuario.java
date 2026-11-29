package br.ufrn.bomfilme.dominio;

import java.time.OffsetDateTime;

/** Alguém que se cadastrou no BomFilme. A senha nunca sai daqui: veja {@link CredencialDoUsuario}. */
public record Usuario(Long id, String nome, String email, Papel papel, OffsetDateTime criadoEm) {
}
