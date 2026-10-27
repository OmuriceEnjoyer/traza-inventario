package com.traza.backend.integration;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base de las pruebas de integración: la aplicación entera contra un PostgreSQL
 * de verdad, no H2 ni mocks.
 *
 * <p>El contenedor es un <strong>singleton</strong>: se arranca una vez para
 * toda la ejecución y no se para entre clases. No lleva {@code @Container} a
 * propósito — con esa anotación, Testcontainers lo pararía al acabar cada clase
 * de prueba, pero Spring <em>reutiliza</em> el mismo contexto para la siguiente
 * (la configuración es idéntica), y esa segunda clase se quedaría apuntando a
 * un contenedor muerto. Lo limpia Ryuk al terminar la JVM.
 *
 * <p>{@code disabledWithoutDocker}: sin Docker las pruebas se saltan en vez de
 * romper {@code ./mvnw test}. En CI siempre hay Docker y el workflow falla si
 * aparecieran como saltadas.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractPostgresContainerTest {

    protected static final PostgreSQLContainer<?> POSTGRES_CONTAINER =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("traza_test")
                    .withUsername("postgres")
                    .withPassword("postgres");

    static {
        // La guarda evita reventar al cargar la clase cuando no hay Docker:
        // en ese caso las pruebas ya salen marcadas como saltadas.
        if (DockerClientFactory.instance().isDockerAvailable()) {
            POSTGRES_CONTAINER.start();
        }
    }

    @DynamicPropertySource
    static void configurePostgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES_CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES_CONTAINER::getUsername);
        registry.add("spring.datasource.password", POSTGRES_CONTAINER::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        // El secreto no tiene valor por defecto en la aplicación (D28): aquí va
        // uno de usar y tirar para que el contexto arranque.
        registry.add("app.jwt.secret",
                () -> "pruebas-de-integracion-de-traza-secreto-largo-suficiente-para-hs512-1234567890");
    }
}
