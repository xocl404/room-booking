package com.roombooking.notification.repository;

import com.roombooking.notification.domain.Contact;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, UUID> {
}
