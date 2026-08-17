package com.roombooking.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.roombooking.booking.domain.BookingStatus;
import com.roombooking.booking.domain.Room;
import com.roombooking.booking.repository.BookingRepository;
import com.roombooking.booking.repository.RoomRepository;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

class BookingRaceConditionIT extends AbstractIntegrationTest {

    private static final int CONCURRENT_REQUESTS = 10;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    void exactlyOneOfManyConcurrentRequestsForTheSameSlotSucceeds() throws InterruptedException {
        Room room = roomRepository.saveAndFlush(new Room("Race Room " + UUID.randomUUID(), 4));

        ZonedDateTime tomorrowAtTen = ZonedDateTime.now(ZoneId.of("Europe/Moscow"))
                .plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Instant start = tomorrowAtTen.toInstant();
        Instant end = start.plusSeconds(3600);
        String requestBody =
                "{\"roomId\":\"" + room.getId() + "\",\"startTime\":\"" + start + "\",\"endTime\":\"" + end + "\"}";

        ExecutorService executor = Executors.newFixedThreadPool(CONCURRENT_REQUESTS);
        CountDownLatch readyLatch = new CountDownLatch(CONCURRENT_REQUESTS);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();

        for (int i = 0; i < CONCURRENT_REQUESTS; i++) {
            UUID userId = UUID.randomUUID();
            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    ResponseEntity<String> response = restTemplate.postForEntity(
                            "/api/bookings", requestEntity(requestBody, userId), String.class);
                    recordOutcome(response.getStatusCode(), successCount, conflictCount);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(CONCURRENT_REQUESTS - 1);

        List<?> activeBookingsForRoom = bookingRepository.findByRoomIdAndStatus(room.getId(), BookingStatus.ACTIVE);
        assertThat(activeBookingsForRoom).hasSize(1);
    }

    private HttpEntity<String> requestEntity(String body, UUID userId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userId.toString());
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private void recordOutcome(HttpStatusCode status, AtomicInteger successCount, AtomicInteger conflictCount) {
        if (status.equals(HttpStatus.CREATED)) {
            successCount.incrementAndGet();
        } else if (status.equals(HttpStatus.CONFLICT)) {
            conflictCount.incrementAndGet();
        }
    }
}
