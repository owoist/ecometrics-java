package com.ecometrics;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

public class Models {

    public record KmInput(double car, double bike, double bus, double rail, double flight) {}

    public record CalcRequest(
            double kwh,
            String diet,
            KmInput km,
            double lpgKg,
            double wasteKg
    ) {}

    public record SaveFootprintRequest(
            String month,
            double kwh,
            String diet,
            KmInput km,
            double lpgKg,
            double wasteKg
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Recommendation(String action, double savingKgPerMonth) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Breakdown(double electricity, double transport, double food, double household) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CalcResult(
            double totalKgCO2e,
            Breakdown breakdown,
            List<Recommendation> recommendations
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FootprintRecord(
            String _id,
            String userId,
            String month,
            Map<String, Object> inputs,
            CalcResult result
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DietShare(String diet, double share) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TrendPoint(String month, double avgKg, int users) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DistBucket(String range, int count) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CommunityStats(
            int users,
            int entries,
            int minUsers,
            boolean enoughData,
            double avgMonthlyKg,
            double medianMonthlyKg,
            Breakdown avgBreakdown,
            List<DietShare> diets,
            List<TrendPoint> trend,
            List<DistBucket> distribution
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PerCapitaBenchmark(
            String region,
            double monthlyKgCO2,
            double annualTonnes,
            int year,
            String source
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Benchmarks(
            String note,
            List<PerCapitaBenchmark> perCapita
    ) {}
}