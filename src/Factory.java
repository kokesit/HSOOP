public class Factory extends Infrastructure {
    private int machineCount;

    public Factory(String name, String location, int condition, int machineCount) {
        super(name, location, condition);
        setMachineCount(machineCount);
    }

    public int getMachineCount() {
        return machineCount;
    }

    public final void setMachineCount(int machineCount) {
        if (machineCount <= 0) {
            throw new InvalidInputException("Machine count must be greater than 0");
        }
        this.machineCount = machineCount;
    }

    @Override
    public double calculateMaintenanceCost() {
        return machineCount * 2000 * (11 - getCondition());
    }

    @Override
    public String getType() {
        return "Factory";
    }

    @Override
    public String getDetails() {
        return "Machines: " + machineCount;
    }

    @Override
    public String getExtraData() {
        return String.valueOf(machineCount);
    }
}
