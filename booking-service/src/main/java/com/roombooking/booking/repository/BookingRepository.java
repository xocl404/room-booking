package com.roombooking.booking.repository;

import com.roombooking.booking.domain.Booking;
import com.roombooking.booking.domain.BookingStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, UUID>, JpaSpecificationExecutor<Booking> {

    List<Booking> findByRoomIdAndStatus(UUID roomId, BookingStatus status);

    List<Booking> findByUserIdAndStatus(UUID userId, BookingStatus status);

    long countByUserIdAndStatusAndStartTimeAfter(UUID userId, BookingStatus status, Instant now);

    @Query("SELECT b FROM Booking b WHERE b.status = :status AND b.reminderSent = false "
            + "AND b.startTime > :now AND b.startTime <= :dueBy")
    List<Booking> findReminderCandidates(
            @Param("status") BookingStatus status, @Param("now") Instant now, @Param("dueBy") Instant dueBy);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Booking b SET b.reminderSent = true WHERE b.id = :id AND b.reminderSent = false")
    int captureReminder(@Param("id") UUID id);
}
