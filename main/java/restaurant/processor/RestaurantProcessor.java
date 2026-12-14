package restaurant.processor;

import restaurant.common.*;
import restaurant.data.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;


public class RestaurantProcessor {

    protected final List<Rating> ratings;
    protected final List<Inspection> inspections;
    protected final List<ZipCode> zipCodes;

    public RestaurantProcessor(RatingReader ratingReader,
                               InspectionReader inspectionReader,
                               ZipCodeReader zipCodeReader) {
        Objects.requireNonNull(ratingReader, "ratingReader must not be null");
        Objects.requireNonNull(inspectionReader, "inspectionReader must not be null");
        Objects.requireNonNull(zipCodeReader, "zipCodeReader must not be null");

        // Load each file once; unmodifiable so callers can't change our data.
        this.ratings = Collections.unmodifiableList(ratingReader.readRatings());
        this.inspections = Collections.unmodifiableList(inspectionReader.readInspections());
        this.zipCodes = Collections.unmodifiableList(zipCodeReader.readZipCodes());
    }



    public Optional<Inspection> getInspectionForRestaurant(String dba) {
        requireNonBlank(dba, "Restaurant name");
        for (Inspection inspection : inspections) {
            if (sameText(inspection.restaurant, dba)) {
                return Optional.of(inspection);
            }
        }
        return Optional.empty();
    }


    public List<RestaurantSummary> getRestaurantsInNeighborhood(String neighborhood) {
        requireNonBlank(neighborhood, "Neighborhood");

        Set<String> zipsInNeighborhood = new HashSet<>();
        for (ZipCode z : zipCodes) {
            // System.out.println(z.neighborhood);
            if (sameText(z.neighborhood, neighborhood)) {
                zipsInNeighborhood.add(z.zip.trim());
            }
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (Rating r : ratings) {
            if (r.zip != null && zipsInNeighborhood.contains(r.zip.trim())) {
                results.add(buildSummary(r));
            }
        }

        results.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        return results;
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** Joins a rating with its inspection (matched by restaurant name). */
    RestaurantSummary buildSummary(Rating r) {
        Optional<Inspection> inspection = Optional.empty();//findInspection(r.restaurant);
        for (Inspection in : inspections) {
            if (sameText(in.restaurant, r.restaurant)) {
                inspection = Optional.of(in);
                break;
            }
        }

        // A restaurant in ratings.csv might still be missing from inspections.csv.
        String street = inspection.map(i -> i.street).orElse("N/A");
        String grade = inspection.map(i -> i.grade).orElse("N/A");
        String score = inspection.map(i -> i.score).orElse("N/A");

        return new RestaurantSummary(
                r.restaurant, street, r.zip, r.cuisine, r.rating, r.priceLevel, grade, score);
    }

    static boolean sameText(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static void requireNonBlank(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be empty.");
        }
    }

    public Optional<RestaurantSummary> getRestaurantInfo(String name) {
        requireNonBlank(name, "Restaurant name");
        for (Rating r : ratings) {
            if (sameText(r.restaurant, name)) {
                return Optional.of(buildSummary(r));
            }
        }
        return Optional.empty();
    }

    /** Galiette 1: Returns matching summaries in alphabetical restaurant-name order. */
    public List<RestaurantSummary> getRestaurantsInNeighborhoodAndCuisine(String neighborhood, String cuisine) {
        requireNonBlank(cuisine, "Cuisine");
        return getRestaurantsInNeighborhood(neighborhood).stream()
                .filter(summary -> sameText(summary.cuisine, cuisine))
                .collect(Collectors.toList());
    }

    /** Galiette 2: Returns the highest-rated summaries for each cuisine, including ties. */
    public List<RestaurantSummary> getBestRestaurantsByCuisineInNeighborhood(String neighborhood) {
        Map<String, List<RestaurantSummary>> winnersByCuisine = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (RestaurantSummary summary : getRestaurantsInNeighborhood(neighborhood)) {
            if (summary.cuisine == null || summary.cuisine.isBlank()) {
                throw new IllegalStateException("Missing cuisine for " + summary.restaurant + ".");
            }
            BigDecimal score;
            try {
                score = new BigDecimal(Objects.toString(summary.rating, "").trim());
            } catch (NumberFormatException e) {
                // Quoted commas can shift cuisine text into the rating column.
                continue;
            }

            String cuisine = summary.cuisine.trim();
            List<RestaurantSummary> winners = winnersByCuisine.get(cuisine);
            if (winners == null) {
                winnersByCuisine.put(cuisine, new ArrayList<>(List.of(summary)));
                continue;
            }

            int comparison = score.compareTo(new BigDecimal(winners.get(0).rating.trim()));
            if (comparison > 0) {
                winners.clear();
            }
            if (comparison >= 0) {
                winners.add(summary);
            }
        }
        return winnersByCuisine.values().stream().flatMap(List::stream).collect(Collectors.toList());
    }

    // ---------------------------------------------------------------------
    // Phase 2, Feature 3: Neighborhood Report
    // ---------------------------------------------------------------------

    /**
     * Builds a report for one neighborhood: number of restaurants, average review
     * rating, average inspection score, average price level, and the most common
     * cuisine(s). Returns an empty Optional if the neighborhood has no restaurants.
     * Throws IllegalArgumentException if the neighborhood is null or blank.
     */
    public Optional<NeighborhoodReport> getNeighborhoodReport(String neighborhood) {
        List<RestaurantSummary> restaurants = getRestaurantsInNeighborhood(neighborhood);  // Phase 1 method: ignores case, throws for blank
        if (restaurants.isEmpty()) {
            return Optional.empty();
        }

        List<String> ratingValues = new ArrayList<>();
        List<String> scoreValues = new ArrayList<>();
        List<String> priceValues = new ArrayList<>();
        // TreeMap keeps the cuisines in alphabetical order, so ties come out sorted.
        // CASE_INSENSITIVE_ORDER makes "Pizza" and "pizza" count as the same cuisine.
        Map<String, Integer> cuisineCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (RestaurantSummary r : restaurants) {
            ratingValues.add(r.rating);
            scoreValues.add(r.inspectionScore);
            priceValues.add(r.priceLevel);
            if (r.cuisine != null && !r.cuisine.isBlank()) {
                String cuisine = r.cuisine.trim();
                cuisineCounts.put(cuisine, cuisineCounts.getOrDefault(cuisine, 0) + 1);
            }
        }

        // Pass 1: find the highest count. Pass 2: keep every cuisine with that count (ties).
        int highestCount = 0;
        for (int count : cuisineCounts.values()) {
            highestCount = Math.max(highestCount, count);
        }
        List<String> mostCommonCuisines = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : cuisineCounts.entrySet()) {
            if (entry.getValue() == highestCount) {
                mostCommonCuisines.add(entry.getKey());
            }
        }

        return Optional.of(new NeighborhoodReport(
                neighborhood.trim(),
                restaurants.size(),
                average(ratingValues),
                average(scoreValues),
                average(priceValues),
                mostCommonCuisines));
    }

    // ---------------------------------------------------------------------
    // Phase 2, Feature 4: Restaurants by Price Level
    // ---------------------------------------------------------------------

    /**
     * Returns the restaurants in the neighborhood whose price level is less than or
     * equal to maxPriceLevel, sorted from most to least expensive (restaurants with
     * the same price level stay in alphabetical order).
     * Throws IllegalArgumentException if maxPriceLevel is not 1-4, or if the
     * neighborhood is null or blank.
     */
    public List<RestaurantSummary> getRestaurantsByPriceLevel(String neighborhood, int maxPriceLevel) {
        if (maxPriceLevel < 1 || maxPriceLevel > 4) {
            throw new IllegalArgumentException("Price level must be between 1 and 4.");
        }

        List<RestaurantSummary> results = new ArrayList<>();
        for (RestaurantSummary r : getRestaurantsInNeighborhood(neighborhood)) {
            Optional<Double> price = parseNumber(r.priceLevel);  // blank or garbled price (comma row) is skipped
            if (price.isPresent() && price.get() <= maxPriceLevel) {
                results.add(r);
            }
        }

        // getRestaurantsInNeighborhood already sorted by name, and List.sort is stable,
        // so restaurants with the same price level keep that alphabetical order.
        // b before a = descending (highest price first)
        results.sort((a, b) -> Double.compare(parseNumber(b.priceLevel).get(), parseNumber(a.priceLevel).get()));
        return results;
    }

    // ---------------------------------------------------------------------
    // Phase 2, Feature 5: Top N Restaurants by Inspection Grade and Rating
    // ---------------------------------------------------------------------

    /**
     * Returns up to n restaurants in the neighborhood with a review rating of at least
     * minRating and an inspection grade of minGrade or better (A > B > C).
     * Restaurants graded Z or without a grade are skipped.
     */
    public List<RestaurantSummary> getTopRestaurantsByGradeAndRating(String neighborhood, double minRating,
                                                                     String minGrade, int n) {
        if (minRating < 0 || minRating > 5) {
            throw new IllegalArgumentException("Rating must be between 0 and 5.0.");
        }
        int maxRank = gradeRank(minGrade);
        if (maxRank == -1) {
            throw new IllegalArgumentException("Grade must be A, B, or C.");
        }
        if (n < 1) {
            throw new IllegalArgumentException("Number of restaurants must be positive.");
        }

        return getRestaurantsInNeighborhood(neighborhood).stream()
                .filter(r -> parseNumber(r.rating).orElse(-1.0) >= minRating)
                .filter(r -> gradeRank(r.inspectionGrade) != -1 && gradeRank(r.inspectionGrade) <= maxRank)
                .limit(n)
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------------------------
    // Phase 2, Feature 6: Restaurants by Cuisine
    // ---------------------------------------------------------------------

    /**
     * Returns every restaurant with the given cuisine, grouped by neighborhood.
     * Neighborhoods are in alphabetical order, and so are the restaurants in each one.
     */
    public Map<String, List<RestaurantSummary>> getRestaurantsByCuisine(String cuisine) {
        requireNonBlank(cuisine, "Cuisine");

        Map<String, String> neighborhoodByZip = new HashMap<>();
        for (ZipCode z : zipCodes) {
            neighborhoodByZip.put(z.zip.trim(), z.neighborhood.trim());
        }

        Map<String, List<RestaurantSummary>> results = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Rating r : ratings) {
            String neighborhood = neighborhoodByZip.get(Objects.toString(r.zip, "").trim());
            if (neighborhood != null && sameText(r.cuisine, cuisine)) {
                results.computeIfAbsent(neighborhood, k -> new ArrayList<>()).add(buildSummary(r));
            }
        }

        for (List<RestaurantSummary> list : results.values()) {
            list.sort((a, b) -> a.restaurant.compareToIgnoreCase(b.restaurant));
        }
        return results;
    }

    // ---------------------------------------------------------------------
    // Phase 2 helpers
    // ---------------------------------------------------------------------

    /** Position of a grade in A, B, C (0 is best); -1 for anything else, like Z or N/A. */
    private static int gradeRank(String grade) {
        return List.of("A", "B", "C").indexOf(Objects.toString(grade, "").trim().toUpperCase());
    }

    /** Average of the values that are numbers; values like "N/A" or "" are skipped. */
    private static Optional<Double> average(List<String> values) {  // divides by usable values only
        double total = 0;
        int count = 0;
        for (String value : values) {
            Optional<Double> number = parseNumber(value);
            if (number.isPresent()) {
                total += number.get();
                count++;
            }
        }
        if (count == 0) {  // nothing usable: no average, and no dividing by zero
            return Optional.empty();
        }
        return Optional.of(total / count);
    }

    /** Turns text like "3.5" into a number; returns empty for null or non-numeric text. */
    private static Optional<Double> parseNumber(String text) {
        if (text == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Double.parseDouble(text.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
