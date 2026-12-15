public class SolarPanel extends Infrastructure {
    private double capacityKw;

    public SolarPanel(String name, String location, int condition, double capacityKw) {
        super(name, location, condition);
        setCapacityKw(capacityKw);
    }

    public double getCapacityKw() {
        return capacityKw;
    }

    public final void setCapacityKw(double capacityKw) {
        if (capacityKw <= 0) {
            throw new InvalidInputException("Capacity (kW) must be greater than 0");
        }
        this.capacityKw = capacityKw;
    }

    @Override
    public double calculateMaintenanceCost() {
        return capacityKw * 300 * (11 - getCondition());
    }

    @Override
    public String getType() {
        return "SolarPanel";
    }

    @Override
    public String getDetails() {
        return "Capacity: " + capacityKw + " kW";
    }

    @Override
    public String getExtraData() {
        return String.valueOf(capacityKw);
    }
}
