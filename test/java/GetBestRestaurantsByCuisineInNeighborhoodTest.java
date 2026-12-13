import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

class GetBestRestaurantsByCuisineInNeighborhoodTest {
    @Test
    void returnsTheHighestNumericReviewRatingForEachCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Apple Cafe", "10027", "Cafe", "4.4"),
                NeighborhoodCuisineTestData.rating("Bravo Cafe", "10030", "Cafe", "04.9"),
                NeighborhoodCuisineTestData.rating("Corner Cafe", "10027", "Cafe", "4.7"),
                NeighborhoodCuisineTestData.rating("Daisy Bakery", "10027", "Bakery", "3.1"));

        List<RestaurantSummary> results = processor.getBestRestaurantsByCuisineInNeighborhood(" hArLeM ");

        assertEquals(List.of("Daisy Bakery", "Bravo Cafe"),
                results.stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
        assertEquals(List.of("Bakery", "Cafe"),
                results.stream().map(summary -> summary.cuisine).collect(Collectors.toList()));
    }

    @Test
    void returnsEveryRestaurantTiedAtTheTopInTheSameCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Bravo Cafe", "10030", " cAfE ", "4.50"),
                NeighborhoodCuisineTestData.rating("Apple Cafe", "10027", "Cafe", "4.5"),
                NeighborhoodCuisineTestData.rating("Corner Cafe", "10027", "CAFE", "4.0"));

        List<RestaurantSummary> results = processor.getBestRestaurantsByCuisineInNeighborhood("Harlem");

        assertEquals(List.of("Apple Cafe", "Bravo Cafe"),
                results.stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
        assertEquals("Broadway", results.get(0).street);
    }

    @Test
    void excludesRestaurantsOutsideTheNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Chelsea Cafe", "10001", "Cafe", "5.0"),
                NeighborhoodCuisineTestData.rating("Chelsea Bakery", "10001", "Bakery", "4.3"),
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "4.1"));

        assertEquals(List.of("Harlem Cafe"), processor.getBestRestaurantsByCuisineInNeighborhood("Harlem")
                .stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
    }

    @Test
    void returnsAnEmptyListForAnUnknownNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "4.1"));

        assertTrue(processor.getBestRestaurantsByCuisineInNeighborhood("Atlantis").isEmpty());
    }

    @Test
    void returnsAnEmptyListForAKnownNeighborhoodWithoutRestaurants() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Chelsea Cafe", "10001", "Cafe", "4.1"));

        assertTrue(processor.getBestRestaurantsByCuisineInNeighborhood("Harlem").isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getBestRestaurantsByCuisineInNeighborhood(null));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getBestRestaurantsByCuisineInNeighborhood(""));
    }

    @Test
    void rejectsWhitespaceOnlyNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getBestRestaurantsByCuisineInNeighborhood(" \t "));
    }

    @Test
    void skipsShiftedRatingAndKeepsTiedWinnersBeforeAndAfterIt() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Apple Cafe", "10027", "Cafe", "4.5"),
                NeighborhoodCuisineTestData.rating("JUICERY HARLEM", "10027", "\"Juice", "Smoothies"),
                NeighborhoodCuisineTestData.rating("Uptown Cafe", "10030", "Cafe", "4.50"));

        List<RestaurantSummary> results = processor.getBestRestaurantsByCuisineInNeighborhood("Harlem");

        assertEquals(List.of("Apple Cafe", "Uptown Cafe"),
                results.stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
    }

    @Test
    void skipsMissingRatingWhenAnotherRestaurantHasAValidRating() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", null),
                NeighborhoodCuisineTestData.rating("Uptown Cafe", "10030", "Cafe", "4.2"));

        List<RestaurantSummary> results = processor.getBestRestaurantsByCuisineInNeighborhood("Harlem");

        assertEquals(1, results.size());
        assertEquals("Uptown Cafe", results.get(0).restaurant);
    }

    @Test
    void returnsAnEmptyListWhenNoRatingIsReadable() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "unrated"));

        assertTrue(processor.getBestRestaurantsByCuisineInNeighborhood("Harlem").isEmpty());
    }

    @Test
    void rejectsARestaurantWithANullCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", null, "4.1"));

        assertThrows(IllegalStateException.class,
                () -> processor.getBestRestaurantsByCuisineInNeighborhood("Harlem"));
    }

    @Test
    void rejectsARestaurantWithABlankCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", " \t ", "4.1"));

        assertThrows(IllegalStateException.class,
                () -> processor.getBestRestaurantsByCuisineInNeighborhood("Harlem"));
    }
}
