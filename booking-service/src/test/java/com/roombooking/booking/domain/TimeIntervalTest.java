package com.roombooking.booking.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TimeIntervalTest {

    private static final Instant BASE = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    void rejectsIntervalWhereStartIsNotBeforeEnd() {
        assertThatThrownBy(() -> new TimeInterval(BASE, BASE))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TimeInterval(BASE.plusSeconds(1), BASE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void detectsOverlapWhenIntervalsCross() {
        TimeInterval first = new TimeInterval(BASE, BASE.plusSeconds(3600));
        TimeInterval second = new TimeInterval(BASE.plusSeconds(1800), BASE.plusSeconds(5400));

        assertThat(first.overlaps(second)).isTrue();
        assertThat(second.overlaps(first)).isTrue();
    }

    @Test
    void doesNotOverlapWhenIntervalsTouchAtBoundary() {
        TimeInterval first = new TimeInterval(BASE, BASE.plusSeconds(3600));
        TimeInterval second = new TimeInterval(BASE.plusSeconds(3600), BASE.plusSeconds(7200));

        assertThat(first.overlaps(second)).isFalse();
        assertThat(second.overlaps(first)).isFalse();
    }

    @Test
    void doesNotOverlapWhenIntervalsAreFarApart() {
        TimeInterval first = new TimeInterval(BASE, BASE.plusSeconds(1800));
        TimeInterval second = new TimeInterval(BASE.plusSeconds(7200), BASE.plusSeconds(9000));

        assertThat(first.overlaps(second)).isFalse();
    }
}
