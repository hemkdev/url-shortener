package dev.hemk.urlshortener.link;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/links")
public class LinkController {

    private final LinkService service;

    public LinkController(LinkService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<LinkResponseDto> create(@RequestBody CreateLinkRequestDto request) {
        String code = service.shorten(request.url());
        URI shortUrl = ServletUriComponentsBuilder.fromCurrentContextPath().path("/{code}").build(code);
        return ResponseEntity.created(shortUrl).body(new LinkResponseDto(code, shortUrl.toString()));
    }
}
