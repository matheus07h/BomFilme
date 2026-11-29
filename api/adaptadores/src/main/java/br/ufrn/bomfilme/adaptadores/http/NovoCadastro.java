package br.ufrn.bomfilme.adaptadores.http;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

/**
 * O bcrypt só usa os primeiros 72 bytes da senha e ignora o resto. Por isso, além do limite
 * em caracteres, a senha é medida em bytes UTF-8: uma letra acentuada ocupa 2.
 */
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

    /** Nulo ou em branco fica para o {@code @NotBlank}, que dá a mensagem certa. */
    @AssertTrue(message = "a senha deve ter no máximo 72 bytes; letras acentuadas contam como 2")
    public boolean isSenhaDentroDoLimiteDoBcrypt() {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() {
        return "NovoCadastro[nome=" + nome + ", email=" + email + ", senha=***]";
    }
}
