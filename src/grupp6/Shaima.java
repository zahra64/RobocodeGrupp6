
package grupp6;

import robocode.TeamRobot;
import robocode.HitWallEvent;
import robocode.ScannedRobotEvent;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.util.Utils;

public class Shaima extends TeamRobot {

    public int hitCount = 0;
    private int enemyCollisionCount = 0;
    private int evasiveTicks = 0;
    private int dodgeDirection = 1;
    private boolean wallAvoiding = false;
    private double enemyBearing = 0;

    public void run() {
        out.println("SHAIMA NEW VERSION");

        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        setTurnRadarRight(Double.POSITIVE_INFINITY);

        while (true) {

            if (isNearWall()) {
                wallAvoiding = true;
                avoidWall();

            } else {
                wallAvoiding = false;

                if (evasiveTicks > 0) {
                    setTurnRight(dodgeDirection * 45);
                    moveRobot(120);
                    evasiveTicks--;

                } else {
                    setTurnRight(enemyBearing + 90);
                    moveRobot(150);
                }
            }

            execute();
        }
    }

    public void onScannedRobot(ScannedRobotEvent event) {

        if (isTeammate(event.getName())) {
            return;
        }
        enemyBearing = event.getBearing();
        double firePower = Math.min(3.0,
                Math.min(getEnergy() / 5.0,
                        400.0 / event.getDistance()));

        firePower = Math.max(0.1, firePower);

        double absoluteBearing = getHeading() + event.getBearing();
        double enemyHeading = event.getHeading();
        double enemyVelocity = event.getVelocity();

        double bulletSpeed = 20 - 3 * firePower;
        double time = event.getDistance() / bulletSpeed;

        double predictedX = getX()
                + Math.sin(Math.toRadians(absoluteBearing)) * event.getDistance()
                + Math.sin(Math.toRadians(enemyHeading)) * enemyVelocity * time;

        double predictedY = getY()
                + Math.cos(Math.toRadians(absoluteBearing)) * event.getDistance()
                + Math.cos(Math.toRadians(enemyHeading)) * enemyVelocity * time;

        predictedX = Math.max(18, Math.min(getBattleFieldWidth() - 18, predictedX));
        predictedY = Math.max(18, Math.min(getBattleFieldHeight() - 18, predictedY));

        double aim = Math.toDegrees(
                Math.atan2(predictedX - getX(), predictedY - getY()));

        double gunError = Utils.normalRelativeAngleDegrees(
                aim - getGunHeading());

        setTurnGunRight(gunError);

        if (getEnergy() > 0.5 && Math.abs(gunError) < 8) {
            setFire(firePower);

            // This method detects enemy robots and ignores teammates.
           // It predicts the enemy's position based on its direction and speed.
           // The robot aims at the predicted position and fires when the gun is aligned.
            // Predict the enemy's future position based on its heading and speed.
        }

    }

    public boolean isNearWall() {
        double margin = 120;

        boolean nearLeft = getX() < margin;
        boolean nearRight = getX() > getBattleFieldWidth() - margin;
        boolean nearBottom = getY() < margin;
        boolean nearTop = getY() > getBattleFieldHeight() - margin;

        return nearLeft || nearRight || nearBottom || nearTop;
    }

    public void avoidWall() {

        double centerX = getBattleFieldWidth() / 2;
        double centerY = getBattleFieldHeight() / 2;

        double dx = centerX - getX();
        double dy = centerY - getY();

        double angleToCenter = Math.toDegrees(
                Math.atan2(dx, dy));

        double turn = Utils.normalRelativeAngleDegrees(
                angleToCenter - getHeading());

        setTurnRight(turn);
        setAhead(180);
    }

    public void onHitWall(HitWallEvent event) {

        wallAvoiding = false;


        double centerX = getBattleFieldWidth() / 2;
        double centerY = getBattleFieldHeight() / 2;

        double dx = centerX - getX();
        double dy = centerY - getY();

        double angleToCenter = Math.toDegrees(
                Math.atan2(dx, dy));

        double turn = Utils.normalRelativeAngleDegrees(
                angleToCenter - getHeading());

        setTurnRight(turn);
    }
    public void onHitByBullet(HitByBulletEvent event) {

        hitCount++;

        evasiveTicks = Math.min(60, 30 + hitCount * 3);

        if (event.getBearing() > 0) {
            dodgeDirection = -1;
        } else {
            dodgeDirection = 1;
        }
    }
    public void onHitRobot(HitRobotEvent event) {

        if (isTeammate(event.getName())) {

            evasiveTicks = 10;
            dodgeDirection = 1;

        } else {

            enemyCollisionCount++;

            evasiveTicks = 20;

            if (enemyCollisionCount >= 3) {
                dodgeDirection = -1;
            } else {
                dodgeDirection = 1;
            }
        }
    }public void moveRobot(double distance) {
        setAhead(distance);
    }
}

