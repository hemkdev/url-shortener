package dev.hemk.urlshortener.link;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

@Repository
public class LinkRepository {

    private final Map<String, String> urlsByCode = new ConcurrentHashMap<>();

    public boolean saveIfNew(String code, String url) {
        return urlsByCode.putIfAbsent(code, url) == null;
    }

    public Optional<String> findUrl(String code) {
        return Optional.ofNullable(urlsByCode.get(code));
    }
}
