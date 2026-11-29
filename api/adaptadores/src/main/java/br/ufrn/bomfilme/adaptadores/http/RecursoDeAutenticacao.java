package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.aplicacao.ServicoDeAutenticacao;
import br.ufrn.bomfilme.dominio.Usuario;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Cadastro, login e consulta do usuário autenticado (issue #15). */
@Path("/auth")
@Produces({MediaType.APPLICATION_JSON, Problema.MEDIA_TYPE})
@Tag(name = "Autenticação")
public class RecursoDeAutenticacao {

    @Inject
    ServicoDeAutenticacao servico;

    @Inject
    JsonWebToken token;

    @POST
    @Path("/cadastro")
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Cadastra um usuário",
            description = "O e-mail é guardado em minúsculas e é único. A senha é guardada só como hash bcrypt.")
    @APIResponse(responseCode = "201", description = "Usuário criado",
            content = @Content(schema = @Schema(implementation = Usuario.class)))
    @APIResponse(responseCode = "400", description = "Corpo ausente ou campos inválidos",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "409", description = "Já existe um usuário com esse e-mail",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public Response cadastrar(@Valid @NotNull(message = "o corpo da requisição é obrigatório") NovoCadastro novo) {
        Usuario usuario = servico.cadastrar(novo.nome(), novo.email(), novo.senha());
        return Response.created(URI.create("/auth/eu")).entity(usuario).build();
    }

    @POST
    @Path("/login")
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Autentica com e-mail e senha",
            description = "Devolve o token a mandar no cabeçalho Authorization: Bearer das rotas protegidas.")
    @APIResponse(responseCode = "200", description = "Credenciais válidas",
            content = @Content(schema = @Schema(implementation = TokenResponse.class)))
    @APIResponse(responseCode = "400", description = "Corpo ausente ou campos em branco",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "401", description = "E-mail ou senha inválidos",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public TokenResponse entrar(@Valid @NotNull(message = "o corpo da requisição é obrigatório") Login login) {
        return TokenResponse.de(servico.entrar(login.email(), login.senha()));
    }

    @GET
    @Path("/eu")
    @Authenticated
    @SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_JWT)
    @Operation(summary = "Mostra o usuário autenticado")
    @APIResponse(responseCode = "200", description = "O dono do token",
            content = @Content(schema = @Schema(implementation = Usuario.class)))
    @APIResponse(responseCode = "401", description = "Sem token, ou token inválido ou expirado",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public Usuario eu() {
        return servico.porId(Long.parseLong(token.getSubject()));
    }
}
