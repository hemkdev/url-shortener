package dev.hemk.urlshortener.link;

import java.net.URI;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

class RedirectControllerTest {

    private LinkService service;
    private RedirectController controller;

    @BeforeEach
    void setUp() {
        service = new LinkService(new LinkRepository());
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
    void redirectReturnsNotFoundForUnknownCode() {
        assertEquals(HttpStatus.NOT_FOUND, controller.redirect("abc1234").getStatusCode());
    }
}
