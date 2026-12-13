import java.util.List;

import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

final class NeighborhoodCuisineTestData {
    private NeighborhoodCuisineTestData() {}

    static Rating rating(String name, String zip, String cuisine, String score) {
        return new Rating(name, zip, cuisine, score, "2");
    }

    static RestaurantProcessor processor(Rating... rows) {
        return new RestaurantProcessor(
                new RatingReader("unused.csv") {
                    @Override
                    public List<Rating> readRatings() {
                        return List.of(rows);
                    }
                },
                new InspectionReader("unused.csv") {
                    @Override
                    public List<Inspection> readInspections() {
                        return List.of(new Inspection("Apple Cafe", "Manhattan", "Broadway", "10027",
                                "No violations", "N", "7", "A", "2025-01-01"));
                    }
                },
                new ZipCodeReader("unused.csv") {
                    @Override
                    public List<ZipCode> readZipCodes() {
                        return List.of(new ZipCode("Manhattan", "Harlem", "10027"),
                                new ZipCode("Manhattan", "Harlem", "10030"),
                                new ZipCode("Manhattan", "Chelsea", "10001"));
                    }
                });
    }
}
