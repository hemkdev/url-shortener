package dev.hemk.urlshortener.link;

import java.util.Optional;

import dev.hemk.urlshortener.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
class LinkRepositoryTest {

    @Autowired
    private LinkRepository repository;

    @Test
    void saveRejectsDuplicateCode() {
        repository.save(new Link("aB3xY9k", "https://www.google.com"));

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(new Link("aB3xY9k", "https://example.com")));
    }

    @Test
    void findByCodeReturnsStoredLink() {
        repository.save(new Link("aB3xY9k", "https://www.google.com"));

        assertEquals("https://www.google.com", repository.findByCode("aB3xY9k").orElseThrow().getUrl());
    }

    @Test
    void findByCodeReturnsEmptyForUnknownCode() {
        assertEquals(Optional.empty(), repository.findByCode("aB3xY9k"));
    }
}
