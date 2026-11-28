package br.ufrn.bomfilme.adaptadores.http;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** O limite de 72 caracteres na senha é o do bcrypt: o que passa disso seria ignorado. */
public record NovoCadastro(
        @NotBlank(message = "o nome é obrigatório")
        @Size(max = 120, message = "o nome deve ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "o e-mail é obrigatório")
        @Email(message = "o e-mail deve ser válido")
        @Size(max = 254, message = "o e-mail deve ter no máximo 254 caracteres")
        String email,

        @NotBlank(message = "a senha é obrigatória")
        @Size(min = 8, max = 72, message = "a senha deve ter entre 8 e 72 caracteres")
        String senha) {

    @Override
    public String toString() {
        return "NovoCadastro[nome=" + nome + ", email=" + email + ", senha=***]";
    }
}
