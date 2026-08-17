package com.roombooking.notification.service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Component
public class EmailTemplateRenderer {

    private final TemplateEngine templateEngine;
    private final ZoneId displayZoneId;
    private final DateTimeFormatter dateTimeFormatter;

    public EmailTemplateRenderer(TemplateEngine templateEngine, ZoneId displayZoneId) {
        this.templateEngine = templateEngine;
        this.displayZoneId = displayZoneId;
        this.dateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withLocale(new Locale("ru"));
    }

    public String renderWelcome(String name) {
        Context context = new Context();
        context.setVariable("name", name);
        return templateEngine.process("welcome", context);
    }

    public String renderBookingConfirmation(String roomName, Instant startTime, Instant endTime, String description) {
        Context context = new Context();
        context.setVariable("roomName", roomName);
        context.setVariable("startTime", format(startTime));
        context.setVariable("endTime", format(endTime));
        context.setVariable("description", description);
        return templateEngine.process("booking-confirmation", context);
    }

    public String renderBookingCancellation(String roomName, Instant startTime) {
        Context context = new Context();
        context.setVariable("roomName", roomName);
        context.setVariable("startTime", format(startTime));
        return templateEngine.process("booking-cancellation", context);
    }

    public String renderBookingReminder(String roomName, Instant startTime) {
        Context context = new Context();
        context.setVariable("roomName", roomName);
        context.setVariable("startTime", format(startTime));
        return templateEngine.process("booking-reminder", context);
    }

    private String format(Instant instant) {
        return dateTimeFormatter.format(instant.atZone(displayZoneId));
    }
}
