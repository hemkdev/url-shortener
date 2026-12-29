package dev.hemk.urlshortener.link;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import dev.hemk.urlshortener.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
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

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
    }

    @Test
    void shortenReturnsSevenCharacterBase62Code() {
        LinkService service = new LinkService(repository);

        String code = service.shorten("https://www.google.com");

        assertTrue(code.matches("[0-9a-zA-Z]{7}"), "unexpected code format: " + code);
    }

    @Test
    void shortenDrawsAgainWhenCodeAlreadyExists() {
        repository.save(new Link("aaaaaaa", "https://www.google.com"));
        Iterator<String> draws = List.of("aaaaaaa", "bbbbbbb").iterator();
        LinkService service = new LinkService(repository) {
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
        LinkService service = new LinkService(repository) {
            @Override
            String generateCode() {
                return "longer-than-the-column";
            }
        };

        assertThrows(DataIntegrityViolationException.class, () -> service.shorten("https://example.com"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"banana", "file:///etc/passwd", "https://hemk.dev/with space", "http://localhost", "https:/hemk.dev"})
    void shortenRejectsInvalidUrl(String url) {
        LinkService service = new LinkService(repository);

        assertThrows(InvalidUrlException.class, () -> service.shorten(url));
        assertEquals(0, repository.count());
    }

    @Test
    void shortenRejectsUrlLongerThanTheColumn() {
        LinkService service = new LinkService(repository);
        String url = "https://example.com/" + "a".repeat(Link.URL_MAX_LENGTH);

        assertThrows(InvalidUrlException.class, () -> service.shorten(url));
    }
}
