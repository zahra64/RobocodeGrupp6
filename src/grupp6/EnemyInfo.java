package grupp6;

// Beskriver en fiende som vår robot har sett.
public class EnemyInfo {

    private final String name;
    private double energy;
    private double distance;
    private long lastSeen;

    public EnemyInfo(String name, double energy, double distance, long lastSeen) {
        this.name = name;
        this.energy = energy;
        this.distance = distance;
        this.lastSeen = lastSeen;
    }

    // Uppdaterar informationen när vi ser fienden igen.
    public void update(double energy, double distance, long lastSeen) {
        this.energy = energy;
        this.distance = distance;
        this.lastSeen = lastSeen;
    }

    public String getName() {
        return name;
    }

    public double getEnergy() {
        return energy;
    }

    public double getDistance() {
        return distance;
    }

    public long getLastSeen() {
        return lastSeen;
    }
}
