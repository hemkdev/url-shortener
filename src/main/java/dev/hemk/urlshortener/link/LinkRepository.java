package dev.hemk.urlshortener.link;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface LinkRepository extends JpaRepository<Link, Long> {

    Optional<Link> findByCode(String code);

    boolean existsByCode(String code);

    // The database does the sum, so two clicks at once cannot overwrite each other.
    @Modifying
    @Transactional
    @Query("UPDATE Link l SET l.clicks = l.clicks + 1 WHERE l.code = :code")
    void incrementClicks(String code);

    @Modifying
    @Transactional
    @Query("DELETE FROM Link l WHERE l.expiresAt < :limit")
    int deleteExpiredBefore(Instant limit);
}
