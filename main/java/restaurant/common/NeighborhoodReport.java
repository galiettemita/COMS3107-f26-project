package restaurant.common;

import java.util.List;
import java.util.Optional;

/** What the UI receives for the Neighborhood Report feature: summary stats for one neighborhood. */
public class NeighborhoodReport {
    public final String neighborhood;
    public final int restaurantCount;
    public final Optional<Double> averageRating;          // empty if no restaurant had a usable rating
    public final Optional<Double> averageInspectionScore; // empty if no restaurant had a usable score
    public final Optional<Double> averagePriceLevel;      // empty if no restaurant had a usable price level
    public final List<String> mostCommonCuisines;         // more than one if there is a tie

    public NeighborhoodReport(String neighborhood, int restaurantCount,
                              Optional<Double> averageRating,
                              Optional<Double> averageInspectionScore,
                              Optional<Double> averagePriceLevel,
                              List<String> mostCommonCuisines) {
        if (neighborhood == null || neighborhood.isBlank()) {
            throw new IllegalArgumentException("Neighborhood must not be empty.");
        }
        if (restaurantCount < 1) {
            throw new IllegalArgumentException("A report needs at least one restaurant.");
        }
        if (averageRating == null || averageInspectionScore == null
                || averagePriceLevel == null || mostCommonCuisines == null) {
            throw new IllegalArgumentException("Report fields must not be null.");
        }
        this.neighborhood = neighborhood;
        this.restaurantCount = restaurantCount;
        this.averageRating = averageRating;
        this.averageInspectionScore = averageInspectionScore;
        this.averagePriceLevel = averagePriceLevel;
        this.mostCommonCuisines = List.copyOf(mostCommonCuisines);
    }

    /** Shows an average with 2 decimal places, or "N/A" if there was nothing to average. */
    private static String format(Optional<Double> average) {
        return average.map(a -> String.format("%.2f", a)).orElse("N/A");
    }

    @Override
    public String toString() {
        String cuisines = mostCommonCuisines.isEmpty() ? "N/A" : String.join(", ", mostCommonCuisines);
        return "Neighborhood report for " + neighborhood
                + "\nNumber of restaurants: " + restaurantCount
                + "\nAverage review rating: " + format(averageRating)
                + "\nAverage inspection score: " + format(averageInspectionScore)
                + "\nAverage price level: " + format(averagePriceLevel)
                + "\nMost common cuisine: " + cuisines;
    }
}
