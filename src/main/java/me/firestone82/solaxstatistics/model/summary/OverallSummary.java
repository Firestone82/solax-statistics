package me.firestone82.solaxstatistics.model.summary;

import lombok.Getter;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Getter
public class OverallSummary {
    /**
     * Price (CZK/kWh) charged for the energy imported from "self" above what was exported to it in the month.
     */
    public static final double OVERFLOW_SURCHARGE_PRICE = 4.5;

    private final YearMonth date;
    private final List<SummaryRow> quarterHourly;
    private final List<SummaryRow> hourly;
    private final List<SummaryRow> daily;
    private final SummaryRow total;

    public OverallSummary(YearMonth date, List<SummaryRow> quarterHourly) {
        this.date = date;
        this.quarterHourly = quarterHourly;
        this.hourly = SummaryRow.aggregate(quarterHourly, SummaryRow.Granularity.HOUR);

        List<SummaryRow> daily = SummaryRow.aggregate(this.hourly, SummaryRow.Granularity.DAY);
        this.daily = preprocessExportSelf(daily, false);

        // Calculate self export revenue
        SummaryRow total = SummaryRow.aggregate(daily, SummaryRow.Granularity.MONTH).getFirst();
        this.total = preprocessExportSelf(List.of(total), true).getFirst();
    }

    public static List<SummaryRow> preprocessExportSelf(List<SummaryRow> rows, boolean overflowCharge) {
        List<SummaryRow> closedRows = new ArrayList<>(rows); // Make mutable copy

        closedRows.forEach(row -> {
            if ((row.getExportSelf() - row.getImportSelf()) > 0) {
                row.setExportRevenueSelf((row.getExportSelf() - row.getImportSelf()) * 3.0);
            }

            int hour = row.getDate().getHour();
            if (hour < 6 || hour >= 19 && hour <= 21) {
                row.setImportCostSelf(row.getImportSelf() * 1.1);
            } else {
                row.setImportCostSelf(row.getImportSelf() * 2.1);
            }

            if (overflowCharge) {
                row.setImportCostSelf(row.getImportCostSelf() + getOverflowSurcharge(row));
            }
        });

        return closedRows;
    }

    /**
     * Surcharge for the energy imported from "self" above what was exported to it, 0 when the export covers the import.
     * It is part of {@link SummaryRow#getImportCostSelf()} of the rows processed with the overflow charge (the monthly total).
     */
    public static double getOverflowSurcharge(SummaryRow row) {
        double overflow = row.getImportSelf() - row.getExportSelf();
        return overflow > 0 ? overflow * OVERFLOW_SURCHARGE_PRICE : 0.0;
    }
}
