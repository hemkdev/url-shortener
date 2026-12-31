package dev.hemk.urlshortener.link;

import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import dev.hemk.urlshortener.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

// Without the test transaction, each save commits on its own, as in the running application.
@DataJpaTest
@Import(PostgresTestConfiguration.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class LinkServiceTest {

    @Autowired
    private LinkRepository repository;

    private final LinkCache cache = Mockito.mock(LinkCache.class);

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
    }

    @Test
    void shortenReturnsSevenCharacterBase62Code() {
        LinkService service = new LinkService(repository, cache);

        String code = service.shorten("https://www.google.com");

        assertTrue(code.matches("[0-9a-zA-Z]{7}"), "unexpected code format: " + code);
    }

    @Test
    void shortenDrawsAgainWhenCodeAlreadyExists() {
        repository.save(new Link("aaaaaaa", "https://www.google.com", tomorrow()));
        Iterator<String> draws = List.of("aaaaaaa", "bbbbbbb").iterator();
        LinkService service = new LinkService(repository, cache) {
            @Override
            String generateCode() {
                return draws.next();
            }
        };

        String code = service.shorten("https://example.com");

        assertEquals("bbbbbbb", code);
        assertEquals(Optional.of("https://www.google.com"), service.findUrl("aaaaaaa"));
        assertEquals(Optional.of("https://example.com"), service.findUrl("bbbbbbb"));
    }

    @Test
    void shortenDoesNotRetryWhenViolationIsNotATakenCode() {
        LinkService service = new LinkService(repository, cache) {
            @Override
            String generateCode() {
                return "longer-than-the-column";
            }
        };

        assertThrows(DataIntegrityViolationException.class, () -> service.shorten("https://example.com"));
    }

    @Test
    void visitCountsEveryClickMadeAtTheSameTime() {
        LinkService service = new LinkService(repository, cache);
        String code = service.shorten("https://example.com");

        // close() waits for every submitted click to finish.
        try (ExecutorService threads = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 100; i++) {
                threads.submit(() -> service.visit(code));
            }
        }

        assertEquals(100, repository.findByCode(code).orElseThrow().getClicks());
    }

    @Test
    void visitReturnsTheUrlWhenTheClickCannotBeCounted() {
        LinkRepository failing = Mockito.mock(LinkRepository.class);
        Mockito.when(failing.findByCode("aaaaaaa"))
                .thenReturn(Optional.of(new Link("aaaaaaa", "https://example.com", tomorrow())));
        Mockito.doThrow(new DataAccessResourceFailureException("disk full"))
                .when(failing).incrementClicks("aaaaaaa");

        assertEquals(Optional.of("https://example.com"), new LinkService(failing, cache).visit("aaaaaaa"));
    }

    @Test
    void findUrlCachesALongLivedLinkForTheCacheTimeToLive() {
        repository.save(new Link("aaaaaaa", "https://example.com", tomorrow()));

        new LinkService(repository, cache).findUrl("aaaaaaa");

        Mockito.verify(cache).put("aaaaaaa", "https://example.com", LinkService.CACHE_TTL);
    }

    @Test
    void findUrlNeverCachesALinkPastItsExpiration() {
        repository.save(new Link("aaaaaaa", "https://example.com", Instant.now().plusSeconds(60)));

        new LinkService(repository, cache).findUrl("aaaaaaa");

        ArgumentCaptor<Duration> timeToLive = ArgumentCaptor.forClass(Duration.class);
        Mockito.verify(cache).put(Mockito.eq("aaaaaaa"), Mockito.anyString(), timeToLive.capture());
        long seconds = timeToLive.getValue().getSeconds();
        assertTrue(seconds > 50 && seconds <= 60, "cached for " + timeToLive.getValue());
    }

    @Test
    void shortenSetsTheExpirationThirtyDaysAhead() {
        LinkService service = new LinkService(repository, cache);
        Instant before = Instant.now();

        String code = service.shorten("https://example.com");

        Instant expiresAt = repository.findByCode(code).orElseThrow().getExpiresAt();
        // The database keeps microseconds, so compare with a margin instead of the exact instant.
        Duration lifetime = Duration.between(before, expiresAt);
        assertTrue(lifetime.minus(LinkService.LIFETIME).abs().getSeconds() < 5, "unexpected lifetime: " + lifetime);
    }

    @Test
    void visitNeitherReturnsNorCountsAnExpiredLink() {
        repository.save(new Link("aaaaaaa", "https://example.com", Instant.now().minusSeconds(1)));
        LinkService service = new LinkService(repository, cache);

        assertEquals(Optional.empty(), service.visit("aaaaaaa"));
        assertEquals(0, repository.findByCode("aaaaaaa").orElseThrow().getClicks());
        Mockito.verify(cache, Mockito.never()).put(Mockito.any(), Mockito.any(), Mockito.any());
    }

    @Test
    void deleteExpiredRemovesOnlyLinksExpiredForLongerThanTheRetention() {
        Instant retentionLimit = Instant.now().minus(LinkService.RETENTION);
        repository.save(new Link("aaaaaaa", "https://example.com", retentionLimit.minus(Duration.ofDays(1))));
        repository.save(new Link("bbbbbbb", "https://example.com", retentionLimit.plus(Duration.ofDays(1))));
        repository.save(new Link("ccccccc", "https://example.com", tomorrow()));
        LinkService service = new LinkService(repository, cache);

        assertEquals(1, service.deleteExpired());
        assertFalse(repository.existsByCode("aaaaaaa"));
        assertTrue(repository.existsByCode("bbbbbbb"));
        assertTrue(repository.existsByCode("ccccccc"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"banana", "file:///etc/passwd", "https://hemk.dev/with space", "http://localhost", "https:/hemk.dev"})
    void shortenRejectsInvalidUrl(String url) {
        LinkService service = new LinkService(repository, cache);

        assertThrows(InvalidUrlException.class, () -> service.shorten(url));
        assertEquals(0, repository.count());
    }

    @Test
    void shortenAcceptsUrlAsLongAsTheColumn() {
        LinkService service = new LinkService(repository, cache);
        String prefix = "https://example.com/";
        String url = prefix + "a".repeat(Link.URL_MAX_LENGTH - prefix.length());

        String code = service.shorten(url);

        assertEquals(Optional.of(url), service.findUrl(code));
    }

    @Test
    void shortenRejectsUrlLongerThanTheColumn() {
        LinkService service = new LinkService(repository, cache);
        String url = "https://example.com/" + "a".repeat(Link.URL_MAX_LENGTH);

        assertThrows(InvalidUrlException.class, () -> service.shorten(url));
    }

    private static Instant tomorrow() {
        return Instant.now().plus(Duration.ofDays(1));
    }
}
