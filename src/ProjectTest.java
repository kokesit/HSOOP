import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ProjectTest {
    public static void main(String[] args) throws Exception {
        int beforeTotal = Infrastructure.getTotalAssets();

        List<Infrastructure> assets = new ArrayList<>();
        assets.add(new Road("Ring Road", "Maadi", 7, 12.5));
        assets.add(new Bridge("Nile Bridge", "Downtown", 8, 250.0));
        assets.add(new Factory("Clean Steel Plant", "Industrial Zone", 6, 10));
        assets.add(new Streetlight("Corniche Lamp #14", "Corniche", 5, 150));
        assets.add(new SolarPanel("District Solar Array", "New Cairo", 9, 45.0));
        assets.add(new WaterPipe("Main Trunk Line", "Nasr City", 4, 600.0));
        assets.add(new TrafficSignal("Tahrir Junction", "Downtown", 7, 4));

        assertTrue(Infrastructure.getTotalAssets() == beforeTotal + 7, "Static totalAssets mismatch");
        assertTrue(assets.get(1).getId() > assets.get(0).getId(), "Static nextId did not increment");

        for (Infrastructure asset : assets) {
            assertTrue(asset.calculateMaintenanceCost() > 0, "Cost must be positive for " + asset.getType());
        }

        boolean caught = false;
        try {
            new Streetlight("Bad Light", "Street 9", 5, -10);
        } catch (InvalidInputException e) {
            caught = true;
        }
        assertTrue(caught, "Expected InvalidInputException for negative wattage");

        File tempAssets = File.createTempFile("hsoop_assets_", ".csv");
        tempAssets.deleteOnExit();
        FileHandler.save(assets, tempAssets);
        List<Infrastructure> loadedAssets = FileHandler.load(tempAssets);
        assertTrue(loadedAssets.size() == 7, "Loaded asset count mismatch");

        List<Issue> issues = new ArrayList<>();
        Issue issue = new Issue("Corniche Lamp #14", "Flickering LED", "Needs driver replacement", "High");
        issue.setStatus("In Progress");
        issues.add(issue);

        File tempIssues = File.createTempFile("hsoop_issues_", ".csv");
        tempIssues.deleteOnExit();
        FileHandler.saveIssues(issues, tempIssues);
        List<Issue> loadedIssues = FileHandler.loadIssues(tempIssues);
        assertTrue(loadedIssues.size() == 1, "Loaded issue count mismatch");
        assertTrue("In Progress".equals(loadedIssues.get(0).getStatus()), "Issue status mismatch");

        System.out.println("All HSOOP tests passed (" + loadedAssets.size() + " asset types, " + loadedIssues.size() + " issue).");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
