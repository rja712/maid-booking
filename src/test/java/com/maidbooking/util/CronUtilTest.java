package com.maidbooking.util;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CronUtilTest {

    private static final String EVERY_DAY_AT_9_AM = "0 0 9 * * *";
    private static final LocalDateTime MONDAY_9_AM = LocalDateTime.of(2027, 1, 4, 9, 0);

    @Test
    void oneTimeCronFiresAtTheGivenMoment() {
        String cron = CronUtil.oneTime(MONDAY_9_AM);

        assertThat(cron).isEqualTo("0 0 9 4 1 *");
        assertThat(CronExpression.parse(cron).next(MONDAY_9_AM.minusSeconds(1))).isEqualTo(MONDAY_9_AM);
    }

    @Test
    void occurrencesIncludeTheStartMoment() {
        List<LocalDateTime> occurrences = CronUtil.occurrences(EVERY_DAY_AT_9_AM, MONDAY_9_AM, MONDAY_9_AM.plusDays(1), 10);

        assertThat(occurrences).containsExactly(MONDAY_9_AM);
    }

    @Test
    void occurrencesExcludeTheEndMoment() {
        List<LocalDateTime> occurrences = CronUtil.occurrences(EVERY_DAY_AT_9_AM, MONDAY_9_AM, MONDAY_9_AM.plusDays(2), 10);

        assertThat(occurrences).containsExactly(MONDAY_9_AM, MONDAY_9_AM.plusDays(1));
    }

    @Test
    void occurrencesStopAtMaxCount() {
        List<LocalDateTime> occurrences = CronUtil.occurrences(EVERY_DAY_AT_9_AM, MONDAY_9_AM, MONDAY_9_AM.plusYears(1), 3);

        assertThat(occurrences).containsExactly(MONDAY_9_AM, MONDAY_9_AM.plusDays(1), MONDAY_9_AM.plusDays(2));
    }

    @Test
    void occurrencesAreEmptyWhenCronDoesNotFireInRange() {
        List<LocalDateTime> occurrences = CronUtil.occurrences(EVERY_DAY_AT_9_AM, MONDAY_9_AM.plusHours(1), MONDAY_9_AM.plusHours(5), 10);

        assertThat(occurrences).isEmpty();
    }

    @Test
    void occurrencesRejectZeroMaxCount() {
        assertThatThrownBy(() -> CronUtil.occurrences(EVERY_DAY_AT_9_AM, MONDAY_9_AM, MONDAY_9_AM.plusDays(1), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("maxCount must be greater than 0, but was 0");
    }
}
