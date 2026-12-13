import org.junit.jupiter.api.Test;
import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for RestaurantProcessor.getNeighborhoodReport (Phase 2, Feature 3). */
class GetNeighborhoodReportTest {

    // ------------------------------------------------------------------
    // Helpers: build model objects, and a processor whose readers are
    // mock objects (anonymous subclasses) that return our test data
    // instead of reading the CSV files.
    // ------------------------------------------------------------------

    private static Rating rating(String name, String zip, String cuisine, String rating, String price) {
        return new Rating(name, zip, cuisine, rating, price);
    }

    private static Inspection inspection(String name, String score) {
        return new Inspection(name, "Manhattan", "BROADWAY", "10027", "some violation", "Critical",
                score, "A", "01/01/2026");
    }

    private static ZipCode zip(String neighborhood, String zip) {
        return new ZipCode("Manhattan", neighborhood, zip);
    }

    private static RestaurantProcessor processor(List<Rating> ratings, List<Inspection> inspections,
                                                 List<ZipCode> zipCodes) {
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
                return zipCodes;
            }
        };
        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }

    // ------------------------------------------------------------------
    // Test cases
    // ------------------------------------------------------------------

    @Test
    void neighborhoodWithRestaurants_computesAllStats() {
        RestaurantProcessor p = processor(
                List.of(rating("A PIZZA", "10027", "Pizza", "4.0", "1"),
                        rating("B PIZZA", "10027", "Pizza", "3.0", "2"),
                        rating("C THAI", "10027", "Thai", "5.0", "3"),
                        rating("FAR AWAY", "10001", "Thai", "1.0", "4")),
                List.of(inspection("A PIZZA", "10"),
                        inspection("B PIZZA", "20"),
                        inspection("C THAI", "30"),
                        inspection("FAR AWAY", "99")),
                List.of(zip("Central Harlem", "10027"), zip("Chelsea", "10001")));

        Optional<NeighborhoodReport> result = p.getNeighborhoodReport("Central Harlem");

        assertTrue(result.isPresent());
        NeighborhoodReport report = result.get();
        assertEquals("Central Harlem", report.neighborhood);
        assertEquals(3, report.restaurantCount);
        assertEquals(4.0, report.averageRating.get(), 0.001);
        assertEquals(20.0, report.averageInspectionScore.get(), 0.001);
        assertEquals(2.0, report.averagePriceLevel.get(), 0.001);
        assertEquals(List.of("Pizza"), report.mostCommonCuisines);
    }

    @Test
    void tieForMostCommonCuisine_listsAllAlphabetically() {
        RestaurantProcessor p = processor(
                List.of(rating("A THAI", "10027", "Thai", "4.0", "1"),
                        rating("B PIZZA", "10027", "Pizza", "3.0", "2")),
                List.of(inspection("A THAI", "10"), inspection("B PIZZA", "20")),
                List.of(zip("Central Harlem", "10027")));

        NeighborhoodReport report = p.getNeighborhoodReport("Central Harlem").get();

        assertEquals(List.of("Pizza", "Thai"), report.mostCommonCuisines);
    }

    @Test
    void nonNumericValues_areSkippedInAverages() {
        // B DINER has a non-numeric rating, a blank price level, and no inspection (score "N/A").
        RestaurantProcessor p = processor(
                List.of(rating("A CAFE", "10027", "Cafe", "4.0", "2"),
                        rating("B DINER", "10027", "American", "abc", "")),
                List.of(inspection("A CAFE", "12")),
                List.of(zip("Central Harlem", "10027")));

        NeighborhoodReport report = p.getNeighborhoodReport("Central Harlem").get();

        assertEquals(2, report.restaurantCount);
        assertEquals(4.0, report.averageRating.get(), 0.001);
        assertEquals(12.0, report.averageInspectionScore.get(), 0.001);
        assertEquals(2.0, report.averagePriceLevel.get(), 0.001);
    }

    @Test
    void noUsableValues_averagesAndCuisinesAreEmpty() {
        RestaurantProcessor p = processor(
                List.of(rating("MYSTERY SPOT", "10027", " ", "N/A", null)),
                Collections.emptyList(),
                List.of(zip("Central Harlem", "10027")));

        NeighborhoodReport report = p.getNeighborhoodReport("Central Harlem").get();

        assertEquals(1, report.restaurantCount);
        assertTrue(report.averageRating.isEmpty());
        assertTrue(report.averageInspectionScore.isEmpty());
        assertTrue(report.averagePriceLevel.isEmpty());
        assertTrue(report.mostCommonCuisines.isEmpty());
    }

    @Test
    void ignoresCaseAndWhitespace() {
        RestaurantProcessor p = processor(
                List.of(rating("A CAFE", "10027", "Cafe", "4.0", "2")),
                List.of(inspection("A CAFE", "12")),
                List.of(zip("Central Harlem", "10027")));

        Optional<NeighborhoodReport> result = p.getNeighborhoodReport("  central HARLEM ");

        assertTrue(result.isPresent());
        assertEquals(1, result.get().restaurantCount);
    }

    @Test
    void noRestaurantsInNeighborhood_returnsEmpty() {
        RestaurantProcessor p = processor(
                List.of(rating("A CAFE", "10001", "Cafe", "4.0", "2")),
                List.of(inspection("A CAFE", "12")),
                List.of(zip("Central Harlem", "10027"), zip("Chelsea", "10001")));

        assertTrue(p.getNeighborhoodReport("Central Harlem").isEmpty());
    }

    @Test
    void cuisineCount_ignoresCase() {
        // "Pizza" and "PIZZA" are the same cuisine, so Pizza (2) beats Thai (1).
        RestaurantProcessor p = processor(
                List.of(rating("A PIZZA", "10027", "Pizza", "4.0", "1"),
                        rating("B PIZZA", "10027", "PIZZA", "3.0", "2"),
                        rating("C THAI", "10027", "Thai", "5.0", "3")),
                List.of(inspection("A PIZZA", "10"), inspection("B PIZZA", "20"), inspection("C THAI", "30")),
                List.of(zip("Central Harlem", "10027")));

        NeighborhoodReport report = p.getNeighborhoodReport("Central Harlem").get();

        assertEquals(1, report.mostCommonCuisines.size());
        assertTrue(report.mostCommonCuisines.get(0).equalsIgnoreCase("Pizza"));
    }

    @Test
    void nullNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport(null));
    }

    @Test
    void emptyNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport(""));
    }

    @Test
    void blankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getNeighborhoodReport("   "));
    }
}
