package br.ufrn.bomfilme.adaptadores.http;

import br.ufrn.bomfilme.aplicacao.ServicoDeAvaliacoes;
import br.ufrn.bomfilme.dominio.Avaliacao;
import br.ufrn.bomfilme.dominio.Paginacao;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Consulta pública, publicação com ingresso e moderação por administradores. */
@Path("/filmes/{id}/avaliacoes")
@Produces({MediaType.APPLICATION_JSON, Problema.MEDIA_TYPE})
@Tag(name = "Avaliações")
public class RecursoDeAvaliacoes {

    @Inject
    ServicoDeAvaliacoes servico;

    @Inject
    JsonWebToken token;

    @GET
    @Operation(summary = "Lista as avaliações de um filme",
            description = """
                    Pública, sem login. Paginada, da avaliação mais recente para a mais antiga, \
                    com a média das notas de todas as avaliações do filme.""")
    @APIResponse(responseCode = "200", description = "Página de avaliações, vazia quando o filme não tem nenhuma",
            content = @Content(schema = @Schema(implementation = AvaliacoesDoFilmeResponse.class)))
    @APIResponse(responseCode = "400", description = "Parâmetros de paginação inválidos",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "404", description = "Não existe filme com esse id",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public AvaliacoesDoFilmeResponse listar(
            @Parameter(description = "Id do filme no catálogo") @PathParam("id") long id,
            @Parameter(description = "Índice da página, começando em zero")
            @QueryParam("pagina") @DefaultValue("0")
            @Min(value = 0, message = "pagina deve ser maior ou igual a zero") int pagina,
            @Parameter(description = "Quantidade de avaliações por página, entre 1 e 100")
            @QueryParam("tamanho") @DefaultValue("20")
            @Min(value = 1, message = "tamanho deve ser maior ou igual a um")
            @Max(value = Paginacao.TAMANHO_MAXIMO, message = "tamanho deve ser menor ou igual a 100") int tamanho) {
        return AvaliacoesDoFilmeResponse.de(servico.doFilme(id, pagina, tamanho));
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Authenticated
    @SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_JWT)
    @Operation(summary = "Publica a avaliação do usuário para um filme",
            description = """
                    Só avalia quem tem uma compra confirmada, com ingresso, de uma sessão do \
                    filme que já começou. Cada usuário avalia um filme uma vez. A nota vai de \
                    1 a 5 e o texto é obrigatório, com até 2000 caracteres.""")
    @APIResponse(responseCode = "201", description = "Avaliação publicada",
            content = @Content(schema = @Schema(implementation = AvaliacaoResponse.class)))
    @APIResponse(responseCode = "400", description = "Corpo ausente, nota fora de 1 a 5 ou texto vazio ou longo demais",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "401", description = "Sem token, ou token inválido ou expirado",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "404", description = "Não existe filme com esse id",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "409", description = "O usuário já avaliou esse filme",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "422", description = "O usuário não tem ingresso de uma sessão do filme que já começou",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public Response publicar(
            @Parameter(description = "Id do filme no catálogo") @PathParam("id") long id,
            @Valid @NotNull(message = "o corpo da requisição é obrigatório") NovaAvaliacao nova) {
        Avaliacao avaliacao = servico.publicar(Long.parseLong(token.getSubject()), id, nova.nota(), nova.texto());
        return Response.status(Response.Status.CREATED).entity(AvaliacaoResponse.de(avaliacao)).build();
    }

    @PUT
    @Path("/{avaliacaoId}")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed(Papeis.ADMIN)
    @SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_JWT)
    @Operation(summary = "Edita o texto de uma avaliação",
            description = "O administrador altera o texto da avaliação. A nota, o autor e a data são preservados.")
    @APIResponse(responseCode = "200", description = "Avaliação editada",
            content = @Content(schema = @Schema(implementation = AvaliacaoResponse.class)))
    @APIResponse(responseCode = "400", description = "Corpo ausente ou texto inválido",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "401", description = "Sem token, ou token inválido ou expirado",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "403", description = "O usuário não tem o papel de administrador",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "404", description = "Filme ou avaliação desse filme não encontrados",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public AvaliacaoResponse editar(
            @Parameter(description = "Id do filme no catálogo") @PathParam("id") long id,
            @Parameter(description = "Id da avaliação") @PathParam("avaliacaoId") long avaliacaoId,
            @Valid @NotNull(message = "o corpo da requisição é obrigatório") EdicaoDeAvaliacao edicao) {
        return AvaliacaoResponse.de(servico.editarTexto(id, avaliacaoId, edicao.texto()));
    }

    @DELETE
    @Path("/{avaliacaoId}")
    @RolesAllowed(Papeis.ADMIN)
    @SecurityRequirement(name = ConfiguracaoOpenApi.ESQUEMA_JWT)
    @Operation(summary = "Remove uma avaliação e recalcula a média do filme")
    @APIResponse(responseCode = "204", description = "Avaliação removida")
    @APIResponse(responseCode = "401", description = "Sem token, ou token inválido ou expirado",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "403", description = "O usuário não tem o papel de administrador",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    @APIResponse(responseCode = "404", description = "Filme ou avaliação desse filme não encontrados",
            content = @Content(mediaType = Problema.MEDIA_TYPE, schema = @Schema(implementation = Problema.class)))
    public void remover(
            @Parameter(description = "Id do filme no catálogo") @PathParam("id") long id,
            @Parameter(description = "Id da avaliação") @PathParam("avaliacaoId") long avaliacaoId) {
        servico.remover(id, avaliacaoId);
    }
}
