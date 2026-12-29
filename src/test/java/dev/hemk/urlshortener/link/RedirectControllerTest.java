package dev.hemk.urlshortener.link;

import java.net.URI;

import dev.hemk.urlshortener.PostgresTestConfiguration;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
class RedirectControllerTest {

    @Autowired
    private LinkRepository repository;

    @Autowired
    private EntityManager entityManager;

    private LinkService service;
    private RedirectController controller;

    @BeforeEach
    void setUp() {
        service = new LinkService(repository);
        controller = new RedirectController(service);
    }

    @Test
    void redirectSendsKnownCodeToOriginalUrl() {
        String code = service.shorten("https://www.google.com");

        ResponseEntity<Void> response = controller.redirect(code);

        assertEquals(HttpStatus.FOUND, response.getStatusCode());
        assertEquals(URI.create("https://www.google.com"), response.getHeaders().getLocation());
    }

    @Test
    void redirectCountsTheClick() {
        String code = service.shorten("https://www.google.com");

        controller.redirect(code);
        // The UPDATE goes straight to the database: forget the cached Link, which still has 0.
        entityManager.clear();

        assertEquals(1, repository.findByCode(code).orElseThrow().getClicks());
    }

    @Test
    void redirectRejectsUnknownCode() {
        assertThrows(LinkNotFoundException.class, () -> controller.redirect("abc1234"));
    }
}
