package dev.hemk.urlshortener.link;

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
}
