package com.maidbooking.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.scheduling.support.CronExpression;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CronUtil {

    public static String oneTime(LocalDateTime dateTime) {
        return "%d %d %d %d %d *".formatted(dateTime.getSecond(), dateTime.getMinute(), dateTime.getHour(), dateTime.getDayOfMonth(), dateTime.getMonthValue());
    }

    public static List<LocalDateTime> occurrences(String cronExpression, LocalDateTime fromInclusive, LocalDateTime toExclusive, int maxCount) {

        if (maxCount <= 0) {
            throw new IllegalArgumentException("maxCount must be greater than 0, but was " + maxCount);
        }

        CronExpression cron = CronExpression.parse(cronExpression);
        List<LocalDateTime> occurrences = new ArrayList<>();
        LocalDateTime justBeforeFrom = fromInclusive.minusNanos(1);
        LocalDateTime occurrence = cron.next(justBeforeFrom);

        while (occurrences.size() < maxCount) {
            boolean outOfRange = occurrence == null || !occurrence.isBefore(toExclusive);
            if (outOfRange) {
                break;
            }
            occurrences.add(occurrence);
            occurrence = cron.next(occurrence);
        }
        return occurrences;
    }
}
