public class Streetlight extends Infrastructure {
    private int wattage;

    public Streetlight(String name, String location, int condition, int wattage) {
        super(name, location, condition); // parent validates name, location, condition
        setWattage(wattage);
    }

    public int getWattage() {
        return wattage;
    }

    public final void setWattage(int wattage) {
        if (wattage <= 0) {
            throw new InvalidInputException("Wattage must be greater than 0");
        }
        this.wattage = wattage;
    }

    @Override
    public double calculateMaintenanceCost() {
        return wattage * 15 * (11 - getCondition()); // worse condition = higher cost
    }

    @Override
    public String getType() {
        return "Streetlight";
    }

    @Override
    public String getDetails() {
        return "Power: " + wattage + " W";
    }

    @Override
    public String getExtraData() {
        return String.valueOf(wattage);
    }
}
