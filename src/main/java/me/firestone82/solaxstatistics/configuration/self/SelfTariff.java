package me.firestone82.solaxstatistics.configuration.self;

import lombok.Data;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Tariff of the "self" connection. Each period applies from its month until the next one takes over, so a change
 * of the contract does not alter the months before it.
 */
@Data
@ConfigurationProperties(prefix = "self")
public class SelfTariff implements InitializingBean {
    private List<SelfTariffPeriod> tariffs = new ArrayList<>();

    /**
     * Fails on startup instead of computing the costs with a wrong or missing tariff.
     */
    @Override
    public void afterPropertiesSet() {
        if (tariffs.isEmpty()) {
            throw new IllegalStateException("No self tariff is configured, self.tariffs needs at least one entry");
        }

        if (tariffs.stream().map(SelfTariffPeriod::getFrom).anyMatch(Objects::isNull)) {
            throw new IllegalStateException("Every self.tariffs entry needs the month it applies from (from: yyyy-MM)");
        }

        if (tariffs.stream().map(SelfTariffPeriod::getFrom).distinct().count() < tariffs.size()) {
            throw new IllegalStateException("Two self.tariffs entries apply from the same month");
        }
    }

    /**
     * Tariff in force in the month, the one with the latest {@code from} which is not after it.
     */
    public SelfTariffPeriod getTariff(YearMonth month) {
        return tariffs.stream()
                .filter(tariff -> !tariff.getFrom().isAfter(month))
                .max(Comparator.comparing(SelfTariffPeriod::getFrom))
                .orElseThrow(() -> new IllegalStateException(
                        "No self tariff applies to %s, the first self.tariffs entry starts later".formatted(month)));
    }
}
