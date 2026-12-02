package me.firestone82.solaxstatistics.configuration.self;

import lombok.Data;

import java.time.YearMonth;

/**
 * Prices (CZK/kWh) of the "self" connection, applied from the month {@code from} until the next period takes over.
 */
@Data
public class SelfTariffPeriod {
    private YearMonth from;

    /**
     * Import price in the day tariff.
     */
    private double importDay;

    /**
     * Import price in the night tariff, see {@link #isNight(int)}.
     */
    private double importNight;

    /**
     * Price paid for the exported energy.
     */
    private double export;

    /**
     * When set, the export is netted against the import: only the export above the import of the period earns
     * {@link #export}, and the monthly import above the export is charged {@link #overflowSurcharge} on top.
     * Otherwise every exported kWh earns {@link #export} and every imported kWh costs its day/night price.
     */
    private boolean netMetering;

    /**
     * Price charged for the monthly import above the export, only with {@link #netMetering}.
     */
    private double overflowSurcharge;

    /**
     * Night tariff hours: before 6:00 and from 19:00 to 22:00.
     */
    public static boolean isNight(int hour) {
        return hour < 6 || hour >= 19 && hour <= 21;
    }

    public double getImportPrice(int hour) {
        return isNight(hour) ? importNight : importDay;
    }
}
