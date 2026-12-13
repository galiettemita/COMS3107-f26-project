import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

class GetRestaurantsInNeighborhoodAndCuisineTest {
    @Test
    void matchesNeighborhoodAndCuisineIgnoringCaseAndOuterSpaces() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Apple Cafe", "10027", " Cafe ", "4.2"));

        List<RestaurantSummary> results = processor.getRestaurantsInNeighborhoodAndCuisine(" hArLeM ", " cAfE ");

        assertEquals(1, results.size());
        RestaurantSummary summary = results.get(0);
        assertEquals("Apple Cafe", summary.restaurant);
        assertEquals("Broadway", summary.street);
        assertEquals("10027", summary.zip);
        assertEquals("4.2", summary.rating);
        assertEquals("2", summary.priceLevel);
        assertEquals("A", summary.inspectionGrade);
        assertEquals("7", summary.inspectionScore);
    }

    @Test
    void returnsMatchesAcrossNeighborhoodZipCodesInAlphabeticalOrder() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("zebra cafe", "10030", "Cafe", "4.0"),
                NeighborhoodCuisineTestData.rating("Bravo Cafe", "10027", "Cafe", "4.4"),
                NeighborhoodCuisineTestData.rating("apple cafe", "10027", "Cafe", "3.9"));

        List<RestaurantSummary> results = processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", "Cafe");

        assertEquals(List.of("apple cafe", "Bravo Cafe", "zebra cafe"),
                results.stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
    }

    @Test
    void excludesMatchesFromOtherNeighborhoods() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Chelsea Cafe", "10001", "Cafe", "4.9"),
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "4.3"));

        assertEquals(List.of("Harlem Cafe"), processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", "Cafe")
                .stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
    }

    @Test
    void excludesOtherCuisinesInTheSameNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Bakery", "10027", "Bakery", "4.9"),
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "4.3"));

        assertEquals(List.of("Harlem Cafe"), processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", "Cafe")
                .stream().map(summary -> summary.restaurant).collect(Collectors.toList()));
    }

    @Test
    void returnsAnEmptyListWhenNoRestaurantServesTheCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "4.3"));

        assertTrue(processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", "Thai").isEmpty());
    }

    @Test
    void returnsAnEmptyListForAnUnknownNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor(
                NeighborhoodCuisineTestData.rating("Harlem Cafe", "10027", "Cafe", "4.3"));

        assertTrue(processor.getRestaurantsInNeighborhoodAndCuisine("Atlantis", "Cafe").isEmpty());
    }

    @Test
    void rejectsNullNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsInNeighborhoodAndCuisine(null, "Cafe"));
    }

    @Test
    void rejectsEmptyNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsInNeighborhoodAndCuisine("", "Cafe"));
    }

    @Test
    void rejectsWhitespaceOnlyNeighborhood() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsInNeighborhoodAndCuisine(" \t ", "Cafe"));
    }

    @Test
    void rejectsNullCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", null));
    }

    @Test
    void rejectsEmptyCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", ""));
    }

    @Test
    void rejectsWhitespaceOnlyCuisine() {
        RestaurantProcessor processor = NeighborhoodCuisineTestData.processor();

        assertThrows(IllegalArgumentException.class,
                () -> processor.getRestaurantsInNeighborhoodAndCuisine("Harlem", " \t "));
    }
}
