package dev.hemk.urlshortener.link;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ExpiredLinkCleanup {

    private final LinkService service;

    public ExpiredLinkCleanup(LinkService service) {
        this.service = service;
    }

    // Every day at 03:00: second, minute, hour, day of month, month, day of week.
    @Scheduled(cron = "0 0 3 * * *", zone = "America/Sao_Paulo")
    public void deleteExpiredLinks() {
        int deleted = service.deleteExpired();
        log.info("expired links deleted: {}", deleted);
    }
}
