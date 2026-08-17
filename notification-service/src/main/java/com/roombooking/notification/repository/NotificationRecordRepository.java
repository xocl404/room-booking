package com.roombooking.notification.repository;

import com.roombooking.notification.domain.NotificationRecord;
import com.roombooking.notification.domain.NotificationStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, UUID> {

    List<NotificationRecord> findByStatusOrderByOccurredAtDesc(NotificationStatus status);

    List<NotificationRecord> findAllByOrderByOccurredAtDesc();
}
