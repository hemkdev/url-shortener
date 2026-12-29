package dev.hemk.urlshortener.link;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RedirectController {

    private final LinkService service;

    public RedirectController(LinkService service) {
        this.service = service;
    }

    @GetMapping("/{code}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        String url = service.findUrl(code).orElseThrow(() -> new LinkNotFoundException(code));
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }
}
