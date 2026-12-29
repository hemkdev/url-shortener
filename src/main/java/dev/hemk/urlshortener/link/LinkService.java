package dev.hemk.urlshortener.link;

import java.net.URI;
import java.net.URISyntaxException;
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
        validate(url);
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

    private void validate(String url) {
        if (url == null) {
            throw new InvalidUrlException("url is required");
        }
        if (url.length() > Link.URL_MAX_LENGTH) {
            throw new InvalidUrlException("url must have at most " + Link.URL_MAX_LENGTH + " characters");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new InvalidUrlException("url is malformed");
        }
        if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new InvalidUrlException("url must start with http or https");
        }
        String host = uri.getHost();
        if (host == null || !host.contains(".")) {
            throw new InvalidUrlException("url must have a host with a domain, such as example.com");
        }
    }

    String generateCode() {
        StringBuilder code = new StringBuilder(Link.CODE_LENGTH);
        for (int i = 0; i < Link.CODE_LENGTH; i++) {
            code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return code.toString();
    }
}
