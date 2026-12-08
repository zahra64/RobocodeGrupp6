package grupp6;

// Beskriver var en lagkamrat var senast vi såg den.
public class TeammateInfo {

    private final String name;
    private double x;
    private double y;
    private long lastSeen;

    public TeammateInfo(String name, double x, double y, long lastSeen) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.lastSeen = lastSeen;
    }

    // Uppdaterar positionen när vi ser lagkamraten igen.
    public void update(double x, double y, long lastSeen) {
        this.x = x;
        this.y = y;
        this.lastSeen = lastSeen;
    }

    public String getName() {
        return name;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public long getLastSeen() {
        return lastSeen;
    }
}
