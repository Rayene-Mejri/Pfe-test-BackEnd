package com.helpdesk.repositories;

import com.helpdesk.entities.ComputerScan;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComputerScanRepository extends JpaRepository<ComputerScan, Long> {

    Optional<ComputerScan> findByCodeHash(String codeHash);

    Optional<ComputerScan> findByIdAndUserId(Long id, Long userId);

    boolean existsByCodeHashAndCompletedAtIsNullAndExpiresAtAfter(String codeHash, Instant now);

    @Modifying
    @Query("delete from ComputerScan s where s.userId = :userId")
    void deleteByUser(@Param("userId") Long userId);

    /** Renvoie 1 pour le premier appel seulement : un code ne sert qu'une fois, même en cas d'envois simultanés. */
    @Modifying(clearAutomatically = true)
    @Query("update ComputerScan s set s.completedAt = :now where s.codeHash = :hash and s.completedAt is null and s.expiresAt > :now")
    int complete(@Param("hash") String hash, @Param("now") Instant now);
}
