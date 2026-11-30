package br.ufrn.bomfilme.adaptadores.seguranca;

import br.ufrn.bomfilme.aplicacao.ServicoDeAutenticacao;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.util.Optional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Promove a administrador, na subida da API, o usuário de {@code bomfilme.admin.email}.
 *
 * <p>Resolve o "primeiro admin": sem isso, ninguém teria permissão para gerenciar o catálogo,
 * e nenhuma rota pode promover alguém sem já exigir um admin. O usuário se cadastra pela API
 * normalmente; com o e-mail dele na variável {@code BOMFILME_ADMIN_EMAIL}, a próxima subida o
 * promove. Rodar de novo não muda nada.
 */
@ApplicationScoped
class PromocaoDoAdministrador {

    private static final Logger LOG = Logger.getLogger(PromocaoDoAdministrador.class);

    @Inject
    ServicoDeAutenticacao autenticacao;

    @ConfigProperty(name = "bomfilme.admin.email")
    Optional<String> email;

    void aoSubir(@Observes StartupEvent evento) {
        email.filter(valor -> !valor.isBlank()).ifPresent(valor -> {
            if (autenticacao.promoverAAdmin(valor)) {
                LOG.infof("usuário %s promovido a administrador", valor);
            } else {
                LOG.warnf("bomfilme.admin.email aponta para %s, que ainda não se cadastrou; "
                        + "cadastre o usuário e reinicie a API", valor);
            }
        });
    }
}
