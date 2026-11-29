package br.ufrn.bomfilme.adaptadores.http;

import jakarta.validation.constraints.NotBlank;

public record Login(
        @NotBlank(message = "o e-mail é obrigatório") String email,
        @NotBlank(message = "a senha é obrigatória") String senha) {

    @Override
    public String toString() {
        return "Login[email=" + email + ", senha=***]";
    }
}
