package com.traza.backend.integration;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base de las pruebas de integración: aplicación entera contra un PostgreSQL de
 * verdad, no H2 ni mocks.
 *
 * <p>El contenedor se comparte entre clases ({@code static}), así que se levanta
 * una sola vez por ejecución.
 *
 * <p>{@code disabledWithoutDocker}: sin Docker estas pruebas se
 * <strong>saltan</strong> en vez de romper {@code ./mvnw test}. Es una comodidad
 * para trabajar en local; en CI, donde Docker siempre está, corren de verdad y
 * ahí es donde hacen de red de seguridad.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractPostgresContainerTest {

    @Container
    protected static final PostgreSQLContainer<?> POSTGRES_CONTAINER =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("traza_test")
                    .withUsername("postgres")
                    .withPassword("postgres");

    @DynamicPropertySource
    static void configurePostgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES_CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES_CONTAINER::getUsername);
        registry.add("spring.datasource.password", POSTGRES_CONTAINER::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        // El secreto no tiene valor por defecto en la aplicacion (D28): aqui va
        // uno de usar y tirar para que el contexto arranque.
        registry.add("app.jwt.secret",
                () -> "pruebas-de-integracion-de-traza-secreto-largo-suficiente-para-hs512-1234567890");
    }
}
