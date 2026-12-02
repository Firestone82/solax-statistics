package me.firestone82.solaxstatistics.model.summary;

import lombok.Getter;
import me.firestone82.solaxstatistics.configuration.self.SelfTariffPeriod;

import java.time.YearMonth;
import java.util.List;

@Getter
public class OverallSummary {
    private final YearMonth date;
    private final SelfTariffPeriod selfTariff;
    private final List<SummaryRow> quarterHourly;
    private final List<SummaryRow> hourly;
    private final List<SummaryRow> daily;
    private final SummaryRow total;

    /**
     * @param quarterHourly rows with the self import cost already priced per quarter (day/night)
     * @param selfTariff    tariff of the "self" connection in force in the month
     */
    public OverallSummary(YearMonth date, List<SummaryRow> quarterHourly, SelfTariffPeriod selfTariff) {
        this.date = date;
        this.selfTariff = selfTariff;
        this.quarterHourly = quarterHourly;
        this.hourly = SummaryRow.aggregate(quarterHourly, SummaryRow.Granularity.HOUR);

        this.daily = SummaryRow.aggregate(this.hourly, SummaryRow.Granularity.DAY);
        this.daily.forEach(row -> applyNetMetering(row, selfTariff, false));

        this.total = SummaryRow.aggregate(this.daily, SummaryRow.Granularity.MONTH).getFirst();
        applyNetMetering(this.total, selfTariff, true);
    }

    /**
     * With a net metering tariff, only the export above the import of the row earns the export price, and the
     * monthly total also gets the overflow surcharge. Without net metering the row keeps the export revenue priced
     * per quarter. The import cost is never touched, it is the sum of the quarters priced at their day/night price.
     */
    private static void applyNetMetering(SummaryRow row, SelfTariffPeriod tariff, boolean overflowCharge) {
        if (!tariff.isNetMetering()) {
            return;
        }

        double surplus = row.getExportSelf() - row.getImportSelf();
        if (surplus > 0) {
            row.setExportRevenueSelf(surplus * tariff.getExport());
        }

        if (overflowCharge) {
            row.setImportCostSelf(row.getImportCostSelf() + getOverflowSurcharge(row, tariff));
        }
    }

    /**
     * Surcharge for the energy imported from "self" above what was exported to it. It is 0 when the export covers
     * the import or the tariff has no net metering. It is part of {@link SummaryRow#getImportCostSelf()} of the total.
     */
    public static double getOverflowSurcharge(SummaryRow row, SelfTariffPeriod tariff) {
        if (!tariff.isNetMetering()) {
            return 0.0;
        }

        double overflow = row.getImportSelf() - row.getExportSelf();
        return overflow > 0 ? overflow * tariff.getOverflowSurcharge() : 0.0;
    }
}
