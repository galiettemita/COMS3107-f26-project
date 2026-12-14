import org.junit.jupiter.api.Test;
import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for RestaurantProcessor.getTopRestaurantsByGradeAndRating (Phase 2, Feature 5). */
class GetTopRestaurantsByGradeAndRatingTest {

    // ------------------------------------------------------------------
    // Helpers: build model objects, and a processor whose readers are
    // mock objects (anonymous subclasses) that return our test data
    // instead of reading the CSV files.
    // ------------------------------------------------------------------

    private static Rating rating(String name, String zip, String rating) {
        return new Rating(name, zip, "Pizza", rating, "2");
    }

    private static Inspection inspection(String name, String grade) {
        return new Inspection(name, "Manhattan", "Broadway", "10027", "some violation", "N",
                "10", grade, "2025-01-01");
    }

    private static RestaurantProcessor processor(List<Rating> ratings, List<Inspection> inspections) {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return inspections;
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return List.of(new ZipCode("Manhattan", "Central Harlem", "10027"),
                        new ZipCode("Manhattan", "Chelsea", "10001"));
            }
        };
        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }

    /** Pulls out just the restaurant names so the results are easy to check. */
    private static List<String> names(List<RestaurantSummary> list) {
        return list.stream().map(r -> r.restaurant).toList();
    }

    // ------------------------------------------------------------------
    // Test cases
    // ------------------------------------------------------------------

    @Test
    void keepsRestaurantsMeetingBothRatingAndGrade() {
        RestaurantProcessor p = processor(
                List.of(rating("GOOD", "10027", "4.5"),
                        rating("LOW RATING", "10027", "3.0"),
                        rating("LOW GRADE", "10027", "4.8"),
                        rating("OTHER HOOD", "10001", "4.9")),
                List.of(inspection("GOOD", "A"),
                        inspection("LOW RATING", "A"),
                        inspection("LOW GRADE", "C"),
                        inspection("OTHER HOOD", "A")));

        List<RestaurantSummary> result = p.getTopRestaurantsByGradeAndRating("Central Harlem", 4.0, "B", 10);

        assertEquals(List.of("GOOD"), names(result));
    }

    @Test
    void ratingAndGradeEqualToMinimum_areIncluded() {
        RestaurantProcessor p = processor(
                List.of(rating("EXACT", "10027", "4.0")),
                List.of(inspection("EXACT", "B")));

        List<RestaurantSummary> result = p.getTopRestaurantsByGradeAndRating("Central Harlem", 4.0, "B", 10);

        assertEquals(List.of("EXACT"), names(result));
    }

    @Test
    void gradeZ_isSkipped() {
        RestaurantProcessor p = processor(
                List.of(rating("PENDING", "10027", "5.0")),
                List.of(inspection("PENDING", "Z")));

        assertTrue(p.getTopRestaurantsByGradeAndRating("Central Harlem", 0, "C", 10).isEmpty());
    }

    @Test
    void missingInspection_isSkipped() {
        RestaurantProcessor p = processor(
                List.of(rating("NO INSPECTION", "10027", "5.0")),
                List.of());

        assertTrue(p.getTopRestaurantsByGradeAndRating("Central Harlem", 0, "C", 10).isEmpty());
    }

    @Test
    void nonNumericRating_isSkipped() {
        RestaurantProcessor p = processor(
                List.of(rating("BAD RATING", "10027", "great")),
                List.of(inspection("BAD RATING", "A")));

        assertTrue(p.getTopRestaurantsByGradeAndRating("Central Harlem", 0, "C", 10).isEmpty());
    }

    @Test
    void returnsAtMostN() {
        RestaurantProcessor p = processor(
                List.of(rating("ONE", "10027", "4.5"),
                        rating("TWO", "10027", "4.5"),
                        rating("THREE", "10027", "4.5")),
                List.of(inspection("ONE", "A"),
                        inspection("TWO", "A"),
                        inspection("THREE", "A")));

        List<RestaurantSummary> result = p.getTopRestaurantsByGradeAndRating("Central Harlem", 4.0, "A", 2);

        assertEquals(2, result.size());
    }

    @Test
    void ignoresCaseOfNeighborhoodAndGrade() {
        RestaurantProcessor p = processor(
                List.of(rating("ONE", "10027", "4.5")),
                List.of(inspection("ONE", "a")));

        List<RestaurantSummary> result = p.getTopRestaurantsByGradeAndRating("  cEnTrAl hArLeM ", 4.0, " b ", 10);

        assertEquals(List.of("ONE"), names(result));
    }

    @Test
    void unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(
                List.of(rating("ONE", "10027", "4.5")),
                List.of(inspection("ONE", "A")));

        List<RestaurantSummary> result = p.getTopRestaurantsByGradeAndRating("Atlantis", 0, "C", 10);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void ratingBelowZero_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of(), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> p.getTopRestaurantsByGradeAndRating("Central Harlem", -0.1, "A", 1));
    }

    @Test
    void ratingAboveFive_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of(), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> p.getTopRestaurantsByGradeAndRating("Central Harlem", 5.1, "A", 1));
    }

    @Test
    void invalidGrade_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of(), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> p.getTopRestaurantsByGradeAndRating("Central Harlem", 4.0, "D", 1));
    }

    @Test
    void zeroRestaurants_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of(), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> p.getTopRestaurantsByGradeAndRating("Central Harlem", 4.0, "A", 0));
    }

    @Test
    void blankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of(), List.of());

        assertThrows(IllegalArgumentException.class,
                () -> p.getTopRestaurantsByGradeAndRating("  ", 4.0, "A", 1));
    }
}
