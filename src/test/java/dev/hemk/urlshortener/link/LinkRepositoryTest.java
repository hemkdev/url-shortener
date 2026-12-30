package dev.hemk.urlshortener.link;

import java.time.Duration;
import java.time.Instant;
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
        repository.save(new Link("aB3xY9k", "https://www.google.com", tomorrow()));

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.save(new Link("aB3xY9k", "https://example.com", tomorrow())));
    }

    @Test
    void findByCodeReturnsStoredLink() {
        repository.save(new Link("aB3xY9k", "https://www.google.com", tomorrow()));

        assertEquals("https://www.google.com", repository.findByCode("aB3xY9k").orElseThrow().getUrl());
    }

    @Test
    void findByCodeReturnsEmptyForUnknownCode() {
        assertEquals(Optional.empty(), repository.findByCode("aB3xY9k"));
    }

    private static Instant tomorrow() {
        return Instant.now().plus(Duration.ofDays(1));
    }
}
