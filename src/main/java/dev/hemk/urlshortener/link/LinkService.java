package dev.hemk.urlshortener.link;

import java.net.URI;
import java.net.URISyntaxException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

@Slf4j
@Service
public class LinkService {

    static final Duration LIFETIME = Duration.ofDays(30);
    static final Duration RETENTION = Duration.ofDays(30);
    static final Duration CACHE_TTL = Duration.ofHours(1);

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private final SecureRandom random = new SecureRandom();
    private final LinkRepository repository;
    private final LinkCache cache;

    public LinkService(LinkRepository repository, LinkCache cache) {
        this.repository = repository;
        this.cache = cache;
    }

    public String shorten(String url) {
        validate(url);
        while (true) {
            String code = generateCode();
            try {
                repository.save(new Link(code, url, Instant.now().plus(LIFETIME)));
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
        Optional<String> cached = cache.get(code);
        if (cached.isPresent()) {
            return cached;
        }
        Optional<Link> link = repository.findByCode(code).filter(found -> !found.isExpired(Instant.now()));
        link.ifPresent(this::cacheUrl);
        return link.map(Link::getUrl);
    }

    // Never longer than the link itself, so Redis drops an expired link on its own.
    private void cacheUrl(Link link) {
        // Read the clock after the query: a slow one must not stretch the entry past the expiration.
        Duration untilExpiry = Duration.between(Instant.now(), link.getExpiresAt());
        if (untilExpiry.isPositive()) {
            cache.put(link.getCode(), link.getUrl(), untilExpiry.compareTo(CACHE_TTL) < 0 ? untilExpiry : CACHE_TTL);
        }
    }

    public Optional<String> visit(String code) {
        Optional<String> url = findUrl(code);
        url.ifPresent(found -> countClick(code));
        return url;
    }

    public int deleteExpired() {
        return repository.deleteExpiredBefore(Instant.now().minus(RETENTION));
    }

    // Counting is secondary: losing a click is better than breaking the redirect.
    private void countClick(String code) {
        try {
            repository.incrementClicks(code);
        } catch (DataAccessException | TransactionException e) {
            log.warn("click not counted for code {}", code, e);
        }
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
