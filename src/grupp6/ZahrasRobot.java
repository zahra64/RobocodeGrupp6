package grupp6;

import robocode.*;

public class ZahrasRobot extends TeamRobot {

    // hur nära en vägg(i pixlar) som räknas som "nära"
    private static final double WALL_MARGIN = 60;

    //minne: 1 = framåt och -1 = bakåt
    private int moveDirection = 1;
    // minne: hur många gånger vi har blivit träffade
    private int timesHit = 0;

    @Override
    public void run() {
        while (true) {
            move();
            // kort svepp med kanonen, så att vi inte står still för länge
            turnGunRight(90);
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        //skjut aldrig på en lagkamrat
        if (isTeammate(e.getName())) {
            return;
        }
        //sikta rakt på fienden innan vi skjuter, så att vi träffar oftare
        aimAt(e.getBearing());
        fire(choosePower(e.getDistance()));
        strafe(e.getBearing());
        // leta direkt efter samma fiende igen
        scan();
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        timesHit++;
        reverseDirection();
        move();
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        if (!isTeammate(e.getName())) {
            // fienden är precis bredvid oss: vrid kanonen och skjut hårt
            aimAt(e.getBearing());
            fire(3);
        }
        reverseDirection();
        move();
    }

    @Override
    public void onHitWall(HitWallEvent e) {
        turnTowardCenter();
        ahead(100);
    }

    // kör ett steg men vänder först om vi är nära en vägg
    private void move() {
        if (isNearWall()) {
            turnTowardCenter();
        } else {
            // sväng lite varje steg så att vi rör oss över hela planen
            turnRight(30);
        }
        ahead(moveDistance() * moveDirection);
    }

    //kör i sidled mot fienden(90 grader), då är vi svårare att träffa
    private void strafe(double enemyBearing) {
        if (isNearWall()) {
            turnTowardCenter();
            ahead(100);
            return;
        }
        turnRight(normalizeAngle(enemyBearing + 90));
        ahead(80 * moveDirection);
    }

    //sant om roboten är nära någon vägg
    private boolean isNearWall() {
        return getX() < WALL_MARGIN
                || getY() < WALL_MARGIN
                || getX() > getBattleFieldWidth() - WALL_MARGIN
                || getY() > getBattleFieldHeight() - WALL_MARGIN;
    }

    //nära fiende= starkt skott, långt bort = svagt skott, lite energi = spara energi
    private double choosePower(double distance) {
        if (getEnergy() < 20) {
            return 1;
        }
        if (distance < 150) {
            return 3;
        }
        if (distance < 400) {
            return 2;
        }
        return 1;
    }

    //efter många träffar kör vi längre, så att vi blir svårare att träffa
    private double moveDistance() {
        if (timesHit > 3) {
            return 200;
        }
        return 100;
    }

    private void reverseDirection() {
        moveDirection = -moveDirection;
    }

    //vrider kanonenn mot en robot,bearing är vinkeln från vår kropp
    private void aimAt(double bearing) {
        double angle = getHeading() + bearing - getGunHeading();
        turnGunRight(normalizeAngle(angle));
    }

    //vrider kroppen mot mitten av planen
    private void turnTowardCenter() {
        double centerX = getBattleFieldWidth() / 2;
        double centerY = getBattleFieldHeight() / 2;
        double angle = Math.toDegrees(Math.atan2(centerX - getX(), centerY - getY()));
        turnRight(normalizeAngle(angle - getHeading()));
        moveDirection = 1;
    }

    //gör om vinkeln till -180 till 180,så att vi allltid vrider den kortaste vägen
    private double normalizeAngle(double angle) {
        while (angle > 180) {
            angle -= 360;
        }
        while (angle < -180) {
            angle += 360;
        }
        return angle;
    }
}