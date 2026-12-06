package grupp6;

import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.HitWallEvent;
import robocode.ScannedRobotEvent;
import robocode.TeamRobot;
import robocode.util.Utils;

import java.awt.Color;

public class Ali extends TeamRobot {

    private static final double WALL_MARGIN = 60;

    // Minne: 1 = framåt, -1 = bakåt. Byts när vi undviker skott.
    private int moveDirection = 1;
    // Minne: fiendens energi förra gången vi såg den.
    private double lastEnemyEnergy = 100;
    // Minne: hur många gånger vi har blivit träffade.
    private int timesHit = 0;

    @Override
    public void run() {
        setColors(Color.BLACK, Color.ORANGE, Color.ORANGE);

        // Kanon och radar rör sig oberoende av kroppen,
        // så att roboten kan köra åt ett håll och sikta åt ett annat.
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);

        while (true) {
            // Om radarn har stannat (ingen fiende låst) snurrar den runt för att söka.
            if (getRadarTurnRemaining() == 0) {
                setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
            }
            // Utför alla set-kommandon under denna tur.
            execute();
        }
    }

    @Override
    public void onScannedRobot(ScannedRobotEvent e) {
        // Skjut aldrig på lagkamrater.
        if (isTeammate(e.getName())) {
            return;
        }

        // Fiendens absoluta vinkel på planen = vår riktning + fiendens relativa vinkel.
        double enemyAngle = getHeadingRadians() + e.getBearingRadians();

        lockRadarOn(enemyAngle);

        if (enemyJustFired(e.getEnergy())) {
            moveDirection = -moveDirection;
        }
        moveAround(e.getBearing());

        double power = choosePower(e.getDistance());
        double aimAngle = predictAimAngle(e, enemyAngle, power);

        // Vrid kanonen kortaste vägen mot den förutsagda punkten.
        setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));

        // Skjut bara när kanonen är sval och nästan riktad rätt.
        if (getGunHeat() == 0 && Math.abs(getGunTurnRemaining()) < 10) {
            setFire(power);
        }
    }

    // Skottstyrka beror på avståndet: nära = starkt skott, långt bort = svagt men snabbt.
    // Med lite egen energi sparar vi energi och skjuter svagt.
    private double choosePower(double distance) {
        double power;
        if (distance < 150) {
            power = 3;
        } else if (distance < 400) {
            power = 2;
        } else {
            power = 1;
        }
        if (getEnergy() < 15) {
            power = Math.min(power, 1);
        }
        return power;
    }

    // Förutsäger var fienden kommer att vara när kulan når fram,
    // om fienden fortsätter rakt fram i samma fart.
    private double predictAimAngle(ScannedRobotEvent e, double enemyAngle, double power) {
        double bulletSpeed = 20 - 3 * power;
        double enemyX = getX() + e.getDistance() * Math.sin(enemyAngle);
        double enemyY = getY() + e.getDistance() * Math.cos(enemyAngle);
        double heading = e.getHeadingRadians();
        double velocity = e.getVelocity();

        // Flytta fienden ett steg i taget tills kulan hinner ikapp.
        int time = 0;
        while (time * bulletSpeed < Math.hypot(enemyX - getX(), enemyY - getY())) {
            time++;
            enemyX += Math.sin(heading) * velocity;
            enemyY += Math.cos(heading) * velocity;
            // Fienden kan inte åka genom väggen.
            enemyX = Math.max(18, Math.min(getBattleFieldWidth() - 18, enemyX));
            enemyY = Math.max(18, Math.min(getBattleFieldHeight() - 18, enemyY));
        }
        return Math.atan2(enemyX - getX(), enemyY - getY());
    }

    // Radarlås: vrider radarn mot fienden och lite förbi (gånger 2),
    // så att fienden alltid finns kvar i radarstrålen nästa tur.
    private void lockRadarOn(double enemyAngle) {
        double radarTurn = Utils.normalRelativeAngle(enemyAngle - getRadarHeadingRadians());
        setTurnRadarRightRadians(radarTurn * 2);
    }

    // Ett skott kostar fienden 0.1 till 3 energi.
    // Sjunker energin så mycket har fienden troligen skjutit.
    private boolean enemyJustFired(double enemyEnergy) {
        double drop = lastEnemyEnergy - enemyEnergy;
        lastEnemyEnergy = enemyEnergy;
        return drop >= 0.1 && drop <= 3.0;
    }

    // Kör i sidled mot fienden (90 grader), då är vi svårast att träffa.
    // Nära väggen kör vi i stället mot mitten av planen.
    private void moveAround(double enemyBearing) {
        if (isNearWall()) {
            driveToCenter();
            return;
        }
        setTurnRight(Utils.normalRelativeAngleDegrees(enemyBearing + 90));
        setAhead(150 * moveDirection);
    }

    // Sant om roboten är närmare än WALL_MARGIN pixlar från någon vägg.
    private boolean isNearWall() {
        return getX() < WALL_MARGIN
                || getY() < WALL_MARGIN
                || getX() > getBattleFieldWidth() - WALL_MARGIN
                || getY() > getBattleFieldHeight() - WALL_MARGIN;
    }

    private void driveToCenter() {
        double centerX = getBattleFieldWidth() / 2;
        double centerY = getBattleFieldHeight() / 2;
        double angleToCenter = Math.atan2(centerX - getX(), centerY - getY());
        setTurnRightRadians(Utils.normalRelativeAngle(angleToCenter - getHeadingRadians()));
        setAhead(150);
        moveDirection = 1;
    }

    @Override
    public void onHitByBullet(HitByBulletEvent e) {
        timesHit++;
        moveDirection = -moveDirection;
    }

    @Override
    public void onHitRobot(HitRobotEvent e) {
        moveDirection = -moveDirection;
    }

    @Override
    public void onHitWall(HitWallEvent e) {
        driveToCenter();
    }
}
