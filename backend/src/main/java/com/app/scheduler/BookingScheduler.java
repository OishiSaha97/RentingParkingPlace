package com.app.scheduler;

import com.app.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookingScheduler {

    private final BookingService bookingService;

    @Scheduled(fixedDelayString = "${app.scheduler.interval-ms:300000}")
    public void closeOldBookings() {
        int updated = bookingService.closeExpiredAndCompletedBookings();
        if (updated > 0) {
            log.info("BookingScheduler: closed {} past bookings", updated);
        }
    }
}
