package dev.hemk.urlshortener.link;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LinkServiceTest {

    @Test
    void shortenReturnsSevenCharacterBase62Code() {
        LinkService service = new LinkService(new LinkRepository());

        String code = service.shorten("https://www.google.com");

        assertTrue(code.matches("[0-9a-zA-Z]{7}"), "unexpected code format: " + code);
    }

    @Test
    void shortenDrawsAgainWhenCodeAlreadyExists() {
        List<String> attempts = new ArrayList<>();
        LinkRepository rejectsFirstCode = new LinkRepository() {
            @Override
            public boolean saveIfNew(String code, String url) {
                attempts.add(code);
                return attempts.size() > 1;
            }
        };
        LinkService service = new LinkService(rejectsFirstCode);

        String code = service.shorten("https://www.google.com");

        assertEquals(2, attempts.size());
        assertEquals(attempts.get(1), code);
    }
}
