package grupp6;

    import robocode.TeamRobot;
    public class MarkosBot extends TeamRobot{
// Remembers how many times the robot was hit private
        int hitsTaken = 0;
// Checks if the robot is close to a wall
    public boolean isNearWall() {
        return getX() < 100 ||
                getY() < 100 ||
                getX() > getBattleFieldWidth() - 100 ||
                getY() > getBattleFieldHeight() - 100;
    }
    // Chooses bullet power based on enemy distance
        public double getFirePower(double distance) {
        if (hitsTaken >= 5) {
            return 1;
        }
        if (distance < 100) {
            return 3;
        }
        if (distance < 300) {
            return 2;
        }
        return 1;
        }
        @Override
        public  void run() {
            setAdjustGunForRobotTurn(true);
            setAdjustRadarForGunTurn(true);

            while (true) {
                if (isNearWall()) {
                    setTurnRight(90);
                    ahead(150);
                } else {
                    ahead(100);
                    turnRight(45);
                }
                turnRadarRight(360);
            }
        }
        @Override
        public void onScannedRobot(robocode.ScannedRobotEvent event) {
            // Never shoot teammates
                if (isTeammate(event.getName())) {
                    return;
                }
                // turn the gun towards the enemy
                turnGunRight(getHeading() - getGunHeading() + event.getBearing());
                // Choose bullet power based on distance
                double power = getFirePower(event.getDistance());
                // Fire at the enemy
                fire(power);

            }
            @Override
        public void onHitByBullet(robocode.HitByBulletEvent event) {
         hitsTaken++;
         turnRight(90);
         ahead(100);
            }
        @Override
        public void onHitRobot(robocode.HitRobotEvent event) {
            // Check if the robot is a teammate
            if (isTeammate(event.getName())) {
                turnRight(90);
                ahead(100);
                return;
            }
            // React when hitting an enemy
            turnGunRight(getHeading() - getGunHeading() + event.getBearing());
            fire(1);
            back(50);
        }
        @Override
        public void onHitWall(robocode.HitWallEvent event) {
        back(100);
        turnRight(90);
        ahead(100);
        }
        }

