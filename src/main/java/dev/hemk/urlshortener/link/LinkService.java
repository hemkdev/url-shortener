package dev.hemk.urlshortener.link;

import java.security.SecureRandom;
import java.util.Optional;

import org.springframework.stereotype.Service;

@Service
public class LinkService {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 7;

    private final SecureRandom random = new SecureRandom();
    private final LinkRepository repository;

    public LinkService(LinkRepository repository) {
        this.repository = repository;
    }

    public String shorten(String url) {
        String code;
        do {
            code = generateCode();
        } while (!repository.saveIfNew(code, url));
        return code;
    }

    public Optional<String> findUrl(String code) {
        return repository.findUrl(code);
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
