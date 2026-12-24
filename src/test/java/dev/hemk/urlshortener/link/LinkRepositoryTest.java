package dev.hemk.urlshortener.link;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LinkRepositoryTest {

    private LinkRepository repository;

    @BeforeEach
    void setUp() {
        repository = new LinkRepository();
    }

    @Test
    void saveIfNewStoresUnusedCode() {
        assertTrue(repository.saveIfNew("aB3xY9k", "https://www.google.com"));
    }

    @Test
    void saveIfNewRejectsDuplicateCode() {
        repository.saveIfNew("aB3xY9k", "https://www.google.com");

        assertFalse(repository.saveIfNew("aB3xY9k", "https://example.com"));
    }

    @Test
    void findUrlReturnsStoredUrl() {
        repository.saveIfNew("aB3xY9k", "https://www.google.com");

        assertEquals(Optional.of("https://www.google.com"), repository.findUrl("aB3xY9k"));
    }

    @Test
    void findUrlReturnsEmptyForUnknownCode() {
        assertEquals(Optional.empty(), repository.findUrl("aB3xY9k"));
    }
}
