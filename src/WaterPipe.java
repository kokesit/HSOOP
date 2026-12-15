public class WaterPipe extends Infrastructure {
    private double diameterMm;

    public WaterPipe(String name, String location, int condition, double diameterMm) {
        super(name, location, condition);
        setDiameterMm(diameterMm);
    }

    public double getDiameterMm() {
        return diameterMm;
    }

    public final void setDiameterMm(double diameterMm) {
        if (diameterMm <= 0) {
            throw new InvalidInputException("Diameter (mm) must be greater than 0");
        }
        this.diameterMm = diameterMm;
    }

    @Override
    public double calculateMaintenanceCost() {
        return diameterMm * 12 * (11 - getCondition());
    }

    @Override
    public String getType() {
        return "WaterPipe";
    }

    @Override
    public String getDetails() {
        return "Diameter: " + diameterMm + " mm";
    }

    @Override
    public String getExtraData() {
        return String.valueOf(diameterMm);
    }
}
