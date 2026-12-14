package restaurant.ui;

import restaurant.common.*;
import restaurant.data.*;
import restaurant.processor.*;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class AppGUI {
    private final RestaurantProcessor processor;
    private final String[] neighborhoods;
    private final JTextArea output = new JTextArea();

    public AppGUI(RestaurantProcessor processor, String[] neighborhoods) {
        this.processor = processor;
        this.neighborhoods = neighborhoods;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                ZipCodeReader zipCodeReader = new ZipCodeReader("nyc-zip-codes.csv");
                RestaurantProcessor processor = new RestaurantProcessor(
                        new RatingReader("ratings.csv"), new InspectionReader("inspections.csv"), zipCodeReader);
                String[] neighborhoods = zipCodeReader.readZipCodes().stream()
                        .map(z -> z.neighborhood.trim())
                        .distinct()
                        .sorted()
                        .toArray(String[]::new);
                new AppGUI(processor, neighborhoods).show();
            } catch (IllegalArgumentException | IllegalStateException e) {
                JOptionPane.showMessageDialog(null, "Could not load the data files: " + e.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    public void show() {
        JFrame frame = new JFrame("NYC Restaurant Finder");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(createContent());
        frame.setSize(1100, 700);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JPanel createContent() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Inspection", inspectionTab());
        tabs.addTab("Restaurant Info", restaurantInfoTab());
        tabs.addTab("Neighborhood", neighborhoodTab());
        tabs.addTab("Neighborhood + Cuisine", neighborhoodAndCuisineTab());
        tabs.addTab("Best by Cuisine", bestByCuisineTab());
        tabs.addTab("Neighborhood Report", neighborhoodReportTab());
        tabs.addTab("Price Level", priceLevelTab());
        tabs.addTab("Top N by Grade and Rating", topRestaurantsTab());
        tabs.addTab("Restaurants by Cuisine", restaurantsByCuisineTab());
        tabs.addChangeListener(e -> output.setText(""));

        output.setEditable(false);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JPanel content = new JPanel(new BorderLayout());
        content.add(tabs, BorderLayout.NORTH);
        content.add(new JScrollPane(output), BorderLayout.CENTER);
        return content;
    }

    // ---------------------------------------------------------------------
    // Phase 1 features
    // ---------------------------------------------------------------------

    private JPanel inspectionTab() {
        JTextField name = new JTextField(25);
        return form(() -> {
            Optional<Inspection> inspection = processor.getInspectionForRestaurant(name.getText());
            display(inspection.map(Inspection::toString).orElse("No data found"));
        }, "Restaurant name:", name);
    }

    private JPanel restaurantInfoTab() {
        JTextField name = new JTextField(25);
        return form(() -> {
            Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name.getText());
            display(summary.map(RestaurantSummary::toString).orElse("No data found"));
        }, "Restaurant name:", name);
    }

    private JPanel neighborhoodTab() {
        JComboBox<String> neighborhood = neighborhoodBox();
        return form(() -> showRestaurants(processor.getRestaurantsInNeighborhood(text(neighborhood)), "No data found"),
                "Neighborhood:", neighborhood);
    }

    // ---------------------------------------------------------------------
    // Phase 2 features
    // ---------------------------------------------------------------------

    private JPanel neighborhoodAndCuisineTab() {
        JComboBox<String> neighborhood = neighborhoodBox();
        JTextField cuisine = new JTextField(15);
        return form(() -> showRestaurants(
                        processor.getRestaurantsInNeighborhoodAndCuisine(text(neighborhood), cuisine.getText()),
                        "No restaurants found"),
                "Neighborhood:", neighborhood, "Cuisine:", cuisine);
    }

    private JPanel bestByCuisineTab() {
        JComboBox<String> neighborhood = neighborhoodBox();
        return form(() -> showRestaurants(
                        processor.getBestRestaurantsByCuisineInNeighborhood(text(neighborhood)),
                        "No restaurants found"),
                "Neighborhood:", neighborhood);
    }

    private JPanel neighborhoodReportTab() {
        JComboBox<String> neighborhood = neighborhoodBox();
        return form(() -> {
            Optional<NeighborhoodReport> report = processor.getNeighborhoodReport(text(neighborhood));
            display(report.map(NeighborhoodReport::toString).orElse("No restaurants found"));
        }, "Neighborhood:", neighborhood);
    }

    private JPanel priceLevelTab() {
        JComboBox<String> neighborhood = neighborhoodBox();
        JTextField price = new JTextField(4);
        return form(() -> {
            Integer level = parseInt(price, 1, 4);
            if (level != null) {
                showRestaurants(processor.getRestaurantsByPriceLevel(text(neighborhood), level),
                        "No restaurants found");
            }
        }, "Neighborhood:", neighborhood, "Max price level (1-4):", price);
    }

    private JPanel topRestaurantsTab() {
        JComboBox<String> neighborhood = neighborhoodBox();
        JTextField rating = new JTextField(4);
        JTextField grade = new JTextField(3);
        JTextField count = new JTextField(4);
        return form(() -> {
            Double minRating = parseRating(rating);
            if (minRating == null) {
                return;
            }
            String minGrade = grade.getText().trim().toUpperCase();
            if (!List.of("A", "B", "C").contains(minGrade)) {
                invalid(grade);
                return;
            }
            Integer n = parseInt(count, 1, Integer.MAX_VALUE);
            if (n == null) {
                return;
            }
            showRestaurants(processor.getTopRestaurantsByGradeAndRating(text(neighborhood), minRating, minGrade, n),
                    "No restaurants found");
        }, "Neighborhood:", neighborhood, "Min rating (0-5.0):", rating,
                "Min grade (A, B, C):", grade, "How many:", count);
    }

    private JPanel restaurantsByCuisineTab() {
        JTextField cuisine = new JTextField(15);
        return form(() -> {
            Map<String, List<RestaurantSummary>> byNeighborhood = processor.getRestaurantsByCuisine(cuisine.getText());
            if (byNeighborhood.isEmpty()) {
                display("No restaurants found");
                return;
            }
            StringBuilder text = new StringBuilder();
            byNeighborhood.forEach((name, list) -> {
                text.append(name).append('\n');
                list.forEach(r -> text.append("    ").append(r).append('\n'));
                text.append('\n');
            });
            display(text.toString());
        }, "Cuisine:", cuisine);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    /** A row of labels and inputs with a Search button; errors from the processor are shown as messages. */
    private JPanel form(Runnable search, Object... parts) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        for (Object part : parts) {
            panel.add(part instanceof String label ? new JLabel(label) : (Component) part);
        }
        JButton button = new JButton("Search");
        button.addActionListener(e -> {
            try {
                search.run();
            } catch (IllegalArgumentException | IllegalStateException ex) {
                display(ex.getMessage());
            }
        });
        panel.add(button);
        return panel;
    }

    /** Neighborhood picker that also lets the user type a name. */
    private JComboBox<String> neighborhoodBox() {
        JComboBox<String> box = new JComboBox<>(neighborhoods);
        box.setEditable(true);
        box.setSelectedItem("");
        return box;
    }

    private static String text(JComboBox<String> box) {
        return Objects.toString(box.getEditor().getItem(), "").trim();
    }

    private void showRestaurants(List<RestaurantSummary> list, String emptyMessage) {
        if (list.isEmpty()) {
            display(emptyMessage);
            return;
        }
        StringBuilder text = new StringBuilder(list.size() + " restaurant(s) found\n\n");
        list.forEach(r -> text.append(r).append('\n'));
        display(text.toString());
    }

    private void display(String text) {
        output.setText(text);
        output.setCaretPosition(0);
    }

    /** Shows "Invalid selection" and puts the cursor back in the field so the user can fix it. */
    private void invalid(JTextField field) {
        display("Invalid selection");
        field.requestFocusInWindow();
        field.selectAll();
    }

    /** Returns the whole number in the field if it is between min and max, otherwise null. */
    private Integer parseInt(JTextField field, int min, int max) {
        try {
            int value = Integer.parseInt(field.getText().trim());
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException e) {
            // not a whole number
        }
        invalid(field);
        return null;
    }

    /** Returns the rating in the field if it is between 0 and 5.0, otherwise null. */
    private Double parseRating(JTextField field) {
        try {
            double value = Double.parseDouble(field.getText().trim());
            if (value >= 0 && value <= 5) {
                return value;
            }
        } catch (NumberFormatException e) {
            // not a number
        }
        invalid(field);
        return null;
    }
}
