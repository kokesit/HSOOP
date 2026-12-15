public class TrafficSignal extends Infrastructure {
    private int intersectionCount;

    public TrafficSignal(String name, String location, int condition, int intersectionCount) {
        super(name, location, condition);
        setIntersectionCount(intersectionCount);
    }

    public int getIntersectionCount() {
        return intersectionCount;
    }

    public final void setIntersectionCount(int intersectionCount) {
        if (intersectionCount <= 0) {
            throw new InvalidInputException("Intersection count must be greater than 0");
        }
        this.intersectionCount = intersectionCount;
    }

    @Override
    public double calculateMaintenanceCost() {
        return intersectionCount * 1200 * (11 - getCondition());
    }

    @Override
    public String getType() {
        return "TrafficSignal";
    }

    @Override
    public String getDetails() {
        return "Intersections: " + intersectionCount;
    }

    @Override
    public String getExtraData() {
        return String.valueOf(intersectionCount);
    }
}
