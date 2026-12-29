package dev.hemk.urlshortener.link;

public class LinkNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LinkNotFoundException(String code) {
        super("No link found for code " + code);
    }
}
