package com.roombooking.booking.service;

import com.roombooking.booking.domain.TimeInterval;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AvailabilityCalculator {

    public List<TimeInterval> computeFreeIntervals(
            TimeInterval window, List<TimeInterval> busyIntervals, Duration minimumFreeDuration) {
        List<TimeInterval> sortedBusy = busyIntervals.stream()
                .filter(window::overlaps)
                .sorted(Comparator.comparing(TimeInterval::start))
                .toList();

        List<TimeInterval> freeIntervals = new ArrayList<>();
        Instant cursor = window.start();
        for (TimeInterval busy : sortedBusy) {
            Instant busyStart = clamp(busy.start(), window);
            Instant busyEnd = clamp(busy.end(), window);
            if (busyStart.isAfter(cursor)) {
                addIfLongEnough(freeIntervals, cursor, busyStart, minimumFreeDuration);
            }
            if (busyEnd.isAfter(cursor)) {
                cursor = busyEnd;
            }
        }
        if (cursor.isBefore(window.end())) {
            addIfLongEnough(freeIntervals, cursor, window.end(), minimumFreeDuration);
        }
        return freeIntervals;
    }

    private Instant clamp(Instant instant, TimeInterval window) {
        if (instant.isBefore(window.start())) {
            return window.start();
        }
        if (instant.isAfter(window.end())) {
            return window.end();
        }
        return instant;
    }

    private void addIfLongEnough(
            List<TimeInterval> freeIntervals, Instant start, Instant end, Duration minimumFreeDuration) {
        if (!start.isBefore(end)) {
            return;
        }
        if (Duration.between(start, end).compareTo(minimumFreeDuration) >= 0) {
            freeIntervals.add(new TimeInterval(start, end));
        }
    }
}
