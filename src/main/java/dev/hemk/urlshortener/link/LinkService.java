package dev.hemk.urlshortener.link;

import java.security.SecureRandom;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class LinkService {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final SecureRandom random = new SecureRandom();
    private final LinkRepository repository;

    public LinkService(LinkRepository repository) {
        this.repository = repository;
    }

    public String shorten(String url) {
        while (true) {
            String code = generateCode();
            try {
                repository.save(new Link(code, url));
                return code;
            } catch (DataIntegrityViolationException e) {
                // Only a taken code is worth another draw; any other violation would fail forever.
                if (!repository.existsByCode(code)) {
                    throw e;
                }
            }
        }
    }

    public Optional<String> findUrl(String code) {
        return repository.findByCode(code).map(Link::getUrl);
    }

    String generateCode() {
        StringBuilder code = new StringBuilder(Link.CODE_LENGTH);
        for (int i = 0; i < Link.CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
