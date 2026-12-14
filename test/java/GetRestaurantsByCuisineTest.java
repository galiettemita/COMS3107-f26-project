import org.junit.jupiter.api.Test;
import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for RestaurantProcessor.getRestaurantsByCuisine (Phase 2, Feature 6). */
class GetRestaurantsByCuisineTest {

    // ------------------------------------------------------------------
    // Helpers: build model objects, and a processor whose readers are
    // mock objects (anonymous subclasses) that return our test data
    // instead of reading the CSV files.
    // ------------------------------------------------------------------

    private static Rating rating(String name, String zip, String cuisine) {
        return new Rating(name, zip, cuisine, "4.0", "2");
    }

    private static RestaurantProcessor processor(List<Rating> ratings) {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return List.of(new Inspection("JOE'S PIZZA", "Manhattan", "Broadway", "10027",
                        "some violation", "N", "7", "A", "2025-01-01"));
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return List.of(new ZipCode("Manhattan", "Central Harlem", "10027"),
                        new ZipCode("Manhattan", "Central Harlem", "10030"),
                        new ZipCode("Manhattan", "Chelsea", "10001"),
                        new ZipCode("Brooklyn", "Bushwick", "11237"));
            }
        };
        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }

    /** Pulls out just the restaurant names so the order is easy to check. */
    private static List<String> names(List<RestaurantSummary> list) {
        return list.stream().map(r -> r.restaurant).toList();
    }

    // ------------------------------------------------------------------
    // Test cases
    // ------------------------------------------------------------------

    @Test
    void returnsSummaryWithInspectionData() {
        RestaurantProcessor p = processor(List.of(rating("JOE'S PIZZA", "10027", "Pizza")));

        RestaurantSummary summary = p.getRestaurantsByCuisine("Pizza").get("Central Harlem").get(0);

        assertEquals("JOE'S PIZZA", summary.restaurant);
        assertEquals("Broadway", summary.street);
        assertEquals("A", summary.inspectionGrade);
        assertEquals("7", summary.inspectionScore);
    }

    @Test
    void neighborhoodsSortedAlphabetically() {
        RestaurantProcessor p = processor(List.of(
                rating("ONE", "10027", "Pizza"),
                rating("TWO", "11237", "Pizza"),
                rating("THREE", "10001", "Pizza")));

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(List.of("Bushwick", "Central Harlem", "Chelsea"), new ArrayList<>(result.keySet()));
    }

    @Test
    void restaurantsInNeighborhoodSortedAlphabetically() {
        RestaurantProcessor p = processor(List.of(
                rating("zebra pizza", "10027", "Pizza"),
                rating("Apple Pizza", "10027", "Pizza"),
                rating("mango pizza", "10027", "Pizza")));

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(List.of("Apple Pizza", "mango pizza", "zebra pizza"), names(result.get("Central Harlem")));
    }

    @Test
    void neighborhoodWithSeveralZips_isOneGroup() {
        RestaurantProcessor p = processor(List.of(
                rating("ONE", "10027", "Pizza"),
                rating("TWO", "10030", "Pizza")));

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(1, result.size());
        assertEquals(List.of("ONE", "TWO"), names(result.get("Central Harlem")));
    }

    @Test
    void ignoresCaseOfCuisine() {
        RestaurantProcessor p = processor(List.of(rating("ONE", "10027", "Pizza")));

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("  pIZZA ");

        assertEquals(List.of("ONE"), names(result.get("Central Harlem")));
    }

    @Test
    void otherCuisines_areExcluded() {
        RestaurantProcessor p = processor(List.of(
                rating("PIZZA PLACE", "10027", "Pizza"),
                rating("TACO PLACE", "10027", "Mexican")));

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Pizza");

        assertEquals(List.of("PIZZA PLACE"), names(result.get("Central Harlem")));
    }

    @Test
    void zipNotInAnyNeighborhood_isSkipped() {
        RestaurantProcessor p = processor(List.of(rating("UNKNOWN ZIP", "99999", "Pizza")));

        assertTrue(p.getRestaurantsByCuisine("Pizza").isEmpty());
    }

    @Test
    void nullZip_isSkipped() {
        RestaurantProcessor p = processor(List.of(rating("NULL ZIP", null, "Pizza")));

        assertTrue(p.getRestaurantsByCuisine("Pizza").isEmpty());
    }

    @Test
    void unknownCuisine_returnsEmptyMap() {
        RestaurantProcessor p = processor(List.of(rating("ONE", "10027", "Pizza")));

        Map<String, List<RestaurantSummary>> result = p.getRestaurantsByCuisine("Martian");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void nullCuisine_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine(null));
    }

    @Test
    void emptyCuisine_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine(""));
    }

    @Test
    void blankCuisine_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(List.of());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByCuisine("   "));
    }
}
