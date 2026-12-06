package grupp6;

// Beskriver en fiende som vår robot har sett.
public class EnemyInfo {

    private final String name;
    private double energy;
    private double distance;
    // Riktningen fienden körde åt (radianer) när vi såg den senast.
    private double heading;
    private long lastSeen;

    public EnemyInfo(String name, double energy, double distance, double heading, long lastSeen) {
        this.name = name;
        this.energy = energy;
        this.distance = distance;
        this.heading = heading;
        this.lastSeen = lastSeen;
    }

    // Uppdaterar informationen när vi ser fienden igen.
    public void update(double energy, double distance, double heading, long lastSeen) {
        this.energy = energy;
        this.distance = distance;
        this.heading = heading;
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

    public double getHeading() {
        return heading;
    }

    public long getLastSeen() {
        return lastSeen;
    }
}
