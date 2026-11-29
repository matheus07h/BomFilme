package br.ufrn.bomfilme.arquitetura;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.quarkus.security.Authenticated;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Toda rota que altera dados declara quem pode chamá-la (issue #17).
 *
 * <p>Uma rota de escrita nova sem {@code @RolesAllowed}, {@code @Authenticated} ou
 * {@code @PermitAll} ficaria aberta a qualquer um sem ninguém perceber. Este teste obriga a
 * decisão a ser explícita, inclusive para as rotas públicas de propósito, como o cadastro.
 */
class RotasDeEscritaTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("br.ufrn.bomfilme.adaptadores.http");

    @Test
    void todaRotaDeEscritaDeclaraQuemPodeChamar() {
        List<String> semDecisao = classes.stream()
                .flatMap(classe -> classe.getMethods().stream())
                .filter(RotasDeEscritaTest::alteraDados)
                .filter(metodo -> !declaraAcesso(metodo))
                .map(JavaMethod::getFullName)
                .toList();

        assertEquals(List.of(), semDecisao,
                "rotas de escrita sem @RolesAllowed, @Authenticated ou @PermitAll");
    }

    private static boolean alteraDados(JavaMethod metodo) {
        return metodo.isAnnotatedWith(POST.class)
                || metodo.isAnnotatedWith(PUT.class)
                || metodo.isAnnotatedWith(DELETE.class);
    }

    private static boolean declaraAcesso(JavaMethod metodo) {
        return metodo.isAnnotatedWith(RolesAllowed.class)
                || metodo.isAnnotatedWith(Authenticated.class)
                || metodo.isAnnotatedWith(PermitAll.class);
    }
}
