package restaurant.ui;

import restaurant.common.*;
import restaurant.processor.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;

public class UI {
    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name.toUpperCase());
        if (inspection.isEmpty()) {
            System.out.println("No data found");
        } else {
            System.out.println(inspection.get());
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name);
        if (summary.isEmpty()) {
            System.out.println("No data found");
        } else {
            System.out.println(summary.get());
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name);
        if (list.isEmpty()) {
            System.out.println("No data found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doNeighborhoodReport(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        Optional<NeighborhoodReport> report;
        try {
            report = processor.getNeighborhoodReport(name);
        } catch (IllegalArgumentException e) {
            // blank neighborhood
            System.out.println("No restaurants found");
            return;
        }
        if (report.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            System.out.println(report.get());
        }
    }

    public void doRestaurantsByPriceLevel(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();

        // Keep asking until the user enters a whole number from 1 to 4.
        int priceLevel = 0;
        while (priceLevel < 1 || priceLevel > 4) {
            System.out.println("Enter a maximum price level (1-4): ");
            try {
                priceLevel = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                priceLevel = 0;
            }
            if (priceLevel < 1 || priceLevel > 4) {
                System.out.println("Invalid selection");
            }
        }

        List<RestaurantSummary> list;
        try {
            list = processor.getRestaurantsByPriceLevel(name, priceLevel);
        } catch (IllegalArgumentException e) {
            // blank neighborhood
            System.out.println("No restaurants found");
            return;
        }
        if (list.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n"
                + "4: Search by Neighborhood and Cuisine\n5: Best Restaurants by Cuisine in Neighborhood\n"
                + "6: Neighborhood Report\n7: Restaurants by Price Level\n"
                + "8: Top N Restaurants by Inspection Grade and Rating\n9: Restaurants by Cuisine\n0: Exit");
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            int option;
            try {
                option = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
                continue;
            }
            if (option == 1){
                doInspectionForRestaurant(scanner);
            } else if (option == 2){
                doRestaurantInfo(scanner);
            } else if (option == 3){
                doRestaurantsInNeighborhood(scanner);
            } else if (option == 4){
                doRestaurantsInNeighborhoodAndCuisine(scanner);
            } else if (option == 5){
                doBestRestaurantsByCuisineInNeighborhood(scanner);
            } else if (option == 6){
                doNeighborhoodReport(scanner);
            } else if (option == 7){
                doRestaurantsByPriceLevel(scanner);
            } else if (option == 8){
                doTopRestaurantsByGradeAndRating(scanner);
            } else if (option == 9){
                doRestaurantsByCuisine(scanner);
            } else if (option == 0){
                break;
            } else {
                System.out.println("Invalid selection");
            }
        }
    }

    public void doRestaurantsInNeighborhoodAndCuisine(Scanner scanner) {
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        try {
            List<RestaurantSummary> results = processor.getRestaurantsInNeighborhoodAndCuisine(neighborhood, cuisine);
            if (results.isEmpty()) {
                System.out.println("No restaurants found");
            } else {
                results.forEach(System.out::println);
            }
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void doBestRestaurantsByCuisineInNeighborhood(Scanner scanner) {
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        try {
            List<RestaurantSummary> results = processor.getBestRestaurantsByCuisineInNeighborhood(neighborhood);
            if (results.isEmpty()) {
                System.out.println("No restaurants found");
            } else {
                results.forEach(System.out::println);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }

    public void doTopRestaurantsByGradeAndRating(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();

        double rating;
        while (true) {
            System.out.println("Enter a minimum review rating (0-5.0): ");
            try {
                rating = Double.parseDouble(scanner.nextLine().trim());
                if (rating >= 0 && rating <= 5) {
                    break;
                }
            } catch (NumberFormatException e) {
                // not a number
            }
            System.out.println("Invalid selection");
        }

        String grade;
        while (true) {
            System.out.println("Enter a minimum inspection grade (A, B, or C): ");
            grade = scanner.nextLine().trim().toUpperCase();
            if (grade.equals("A") || grade.equals("B") || grade.equals("C")) {
                break;
            }
            System.out.println("Invalid selection");
        }

        int n;
        while (true) {
            System.out.println("Enter the number of restaurants to show: ");
            try {
                n = Integer.parseInt(scanner.nextLine().trim());
                if (n > 0) {
                    break;
                }
            } catch (NumberFormatException e) {
                // not a whole number
            }
            System.out.println("Invalid selection");
        }

        List<RestaurantSummary> list;
        try {
            list = processor.getTopRestaurantsByGradeAndRating(name, rating, grade, n);
        } catch (IllegalArgumentException e) {
            // blank neighborhood
            System.out.println("No restaurants found");
            return;
        }
        if (list.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doRestaurantsByCuisine(Scanner scanner){
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        Map<String, List<RestaurantSummary>> results;
        try {
            results = processor.getRestaurantsByCuisine(cuisine);
        } catch (IllegalArgumentException e) {
            // blank cuisine
            System.out.println("No restaurants found");
            return;
        }
        if (results.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            results.forEach((neighborhood, list) -> {
                System.out.println(neighborhood + ":");
                list.forEach(r -> System.out.println("  " + r));
            });
        }
    }

    }



