import org.junit.jupiter.api.Test;
import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Tests for RestaurantProcessor.getRestaurantsByPriceLevel (Phase 2, Feature 4). */
class GetRestaurantsByPriceLevelTest {

    // ------------------------------------------------------------------
    // Helpers: build model objects, and a processor whose readers are
    // mock objects (anonymous subclasses) that return our test data
    // instead of reading the CSV files.
    // ------------------------------------------------------------------

    private static Rating rating(String name, String zip, String price) {
        return new Rating(name, zip, "Pizza", "4.0", price);
    }

    private static ZipCode zip(String neighborhood, String zip) {
        return new ZipCode("Manhattan", neighborhood, zip);
    }

    private static RestaurantProcessor processor(List<Rating> ratings, List<ZipCode> zipCodes) {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return Collections.emptyList();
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

    /** Pulls out just the restaurant names so the order is easy to check. */
    private static List<String> names(List<RestaurantSummary> list) {
        return list.stream().map(r -> r.restaurant).toList();
    }

    // ------------------------------------------------------------------
    // Test cases
    // ------------------------------------------------------------------

    @Test
    void keepsPriceLevelAtOrBelowMax_sortedMostExpensiveFirst() {
        RestaurantProcessor p = processor(
                List.of(rating("CHEAP", "10027", "1"),
                        rating("FANCY", "10027", "3"),
                        rating("MIDDLE", "10027", "2"),
                        rating("TOO FANCY", "10027", "4"),
                        rating("OTHER HOOD", "10001", "1")),
                List.of(zip("Central Harlem", "10027"), zip("Chelsea", "10001")));

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 3);

        assertEquals(List.of("FANCY", "MIDDLE", "CHEAP"), names(result));
    }

    @Test
    void samePriceLevel_staysAlphabetical() {
        RestaurantProcessor p = processor(
                List.of(rating("ZEBRA CAFE", "10027", "2"),
                        rating("APPLE DINER", "10027", "2"),
                        rating("MANGO GRILL", "10027", "1")),
                List.of(zip("Central Harlem", "10027")));

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 2);

        assertEquals(List.of("APPLE DINER", "ZEBRA CAFE", "MANGO GRILL"), names(result));
    }

    @Test
    void missingOrNonNumericPriceLevel_isSkipped() {
        RestaurantProcessor p = processor(
                List.of(rating("GOOD DATA", "10027", "2"),
                        rating("BLANK PRICE", "10027", ""),
                        rating("WORD PRICE", "10027", "cheap"),
                        rating("NULL PRICE", "10027", null)),
                List.of(zip("Central Harlem", "10027")));

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("Central Harlem", 4);

        assertEquals(List.of("GOOD DATA"), names(result));
    }

    @Test
    void lowestPriceLevel_isAccepted() {
        RestaurantProcessor p = processor(
                List.of(rating("CHEAP", "10027", "1"), rating("FANCY", "10027", "4")),
                List.of(zip("Central Harlem", "10027")));

        assertEquals(List.of("CHEAP"), names(p.getRestaurantsByPriceLevel("Central Harlem", 1)));
    }

    @Test
    void highestPriceLevel_isAccepted() {
        RestaurantProcessor p = processor(
                List.of(rating("CHEAP", "10027", "1"), rating("FANCY", "10027", "4")),
                List.of(zip("Central Harlem", "10027")));

        assertEquals(List.of("FANCY", "CHEAP"), names(p.getRestaurantsByPriceLevel("Central Harlem", 4)));
    }

    @Test
    void ignoresCaseAndWhitespaceInNeighborhood() {
        RestaurantProcessor p = processor(
                List.of(rating("CHEAP", "10027", "1")),
                List.of(zip("Central Harlem", "10027")));

        List<RestaurantSummary> result = p.getRestaurantsByPriceLevel("  CENTRAL harlem ", 2);

        assertEquals(List.of("CHEAP"), names(result));
    }

    @Test
    void nothingAtOrBelowMax_returnsEmptyList() {
        RestaurantProcessor p = processor(
                List.of(rating("FANCY", "10027", "4")),
                List.of(zip("Central Harlem", "10027")));

        assertTrue(p.getRestaurantsByPriceLevel("Central Harlem", 1).isEmpty());
    }

    @Test
    void unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(
                List.of(rating("CHEAP", "10027", "1")),
                List.of(zip("Central Harlem", "10027")));

        assertTrue(p.getRestaurantsByPriceLevel("Atlantis", 2).isEmpty());
    }

    @Test
    void priceLevelBelowRange_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("Central Harlem", 0));
    }

    @Test
    void priceLevelAboveRange_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("Central Harlem", 5));
    }

    @Test
    void nullNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel(null, 2));
    }

    @Test
    void emptyNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("", 2));
    }

    @Test
    void blankNeighborhood_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(Collections.emptyList(), Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsByPriceLevel("   ", 2));
    }
}
