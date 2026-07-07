package com.rentalsaas.booking.scheduler;

import com.rentalsaas.booking.repository.AvailabilityLockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Scheduled job to clean up expired quote holds
 * Runs every hour to release availability locks from expired quotes
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExpiredQuoteCleanupJob {

    private final AvailabilityLockRepository availabilityLockRepository;

    /**
     * Clean up expired quote holds every hour
     * Cron: 0 0 * * * * = Every hour at minute 0
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanupExpiredQuoteHolds() {
        try {
            LocalDateTime now = LocalDateTime.now();
            int deletedCount = availabilityLockRepository.deleteExpiredQuoteHolds(now);
            
            if (deletedCount > 0) {
                log.info("Cleaned up {} expired quote holds", deletedCount);
            }
        } catch (Exception e) {
            log.error("Error cleaning up expired quote holds", e);
        }
    }
}
