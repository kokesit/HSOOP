import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class FileHandler {

    private static final String HEADER = "Type,Name,Location,Condition,ExtraData,MaintenanceScheduled";
    private static final String ISSUE_HEADER = "AssetName,Title,Description,Priority,Status";

    public static void save(List<Infrastructure> items, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write(HEADER);
            writer.newLine();
            for (Infrastructure item : items) {
                writer.write(String.join(",",
                        item.getType(),
                        quote(item.getname()),
                        quote(item.getlocation()),
                        String.valueOf(item.getCondition()),
                        item.getExtraData(),
                        String.valueOf(item.isMaintenanceScheduled())));
                writer.newLine();
            }
        }
    }

    public static List<Infrastructure> load(File file) throws IOException {
        List<Infrastructure> items = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || (lineNumber == 1 && line.equals(HEADER))) {
                    continue;
                }
                try {
                    items.add(parseLine(line));
                } catch (InvalidInputException | NumberFormatException e) {
                    throw new InvalidInputException("Line " + lineNumber + ": " + e.getMessage());
                }
            }
        }
        return items;
    }

    public static void saveIssues(List<Issue> issues, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
            writer.write(ISSUE_HEADER);
            writer.newLine();
            for (Issue issue : issues) {
                writer.write(String.join(",",
                        quote(issue.getAssetName()),
                        quote(issue.getTitle()),
                        quote(issue.getDescription()),
                        quote(issue.getPriority()),
                        quote(issue.getStatus())));
                writer.newLine();
            }
        }
    }

    public static List<Issue> loadIssues(File file) throws IOException {
        List<Issue> issues = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || (lineNumber == 1 && line.equals(ISSUE_HEADER))) {
                    continue;
                }
                List<String> fields = splitCsv(line);
                if (fields.size() != 5) {
                    throw new InvalidInputException("Line " + lineNumber + ": expected 5 fields but found " + fields.size());
                }
                issues.add(new Issue(
                        fields.get(0),
                        fields.get(1),
                        fields.get(2),
                        fields.get(3),
                        fields.get(4)));
            }
        }
        return issues;
    }

    private static Infrastructure parseLine(String line) {
        List<String> fields = splitCsv(line);
        if (fields.size() != 6) {
            throw new InvalidInputException("expected 6 fields but found " + fields.size());
        }
        String type = fields.get(0);
        String name = fields.get(1);
        String location = fields.get(2);
        int condition = Integer.parseInt(fields.get(3).trim());
        String extra = fields.get(4).trim();
        boolean scheduled = Boolean.parseBoolean(fields.get(5).trim());

        Infrastructure item = createInfrastructure(type, name, location, condition, extra);
        if (scheduled) {
            item.scheduleMaintenance();
        }
        return item;
    }

    public static Infrastructure createInfrastructure(String type, String name, String location,
                                                      int condition, String extra) {
        switch (type) {
            case "Road":
                return new Road(name, location, condition, Double.parseDouble(extra));
            case "Bridge":
                return new Bridge(name, location, condition, Double.parseDouble(extra));
            case "Factory":
                return new Factory(name, location, condition, Integer.parseInt(extra));
            case "Streetlight":
                return new Streetlight(name, location, condition, Integer.parseInt(extra));
            case "SolarPanel":
                return new SolarPanel(name, location, condition, Double.parseDouble(extra));
            case "WaterPipe":
                return new WaterPipe(name, location, condition, Double.parseDouble(extra));
            case "TrafficSignal":
                return new TrafficSignal(name, location, condition, Integer.parseInt(extra));
            default:
                throw new InvalidInputException("Unknown type: " + type);
        }
    }

    private static String quote(String text) {
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static List<String> splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
