package grupp6;

import robocode.BulletHitEvent;
import robocode.BulletMissedEvent;
import robocode.HitByBulletEvent;
import robocode.HitRobotEvent;
import robocode.HitWallEvent;
import robocode.MessageEvent;
import robocode.RobotDeathEvent;
import robocode.ScannedRobotEvent;
import robocode.TeamRobot;
import robocode.util.Utils;

import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;

public class Ali extends TeamRobot {

    private static final double WALL_MARGIN = 60;
    // Fiender som inte setts på så här många turer räknas som gammal information.
    private static final long MAX_INFO_AGE = 30;
    // Tre siktmetoder: fienden fortsätter framåt (1), står still (0) eller vänder (-1).
    private static final double[] LEAD_FACTORS = {1, 0, -1};
    // Så många missar i rad innan vi byter siktmetod.
    private static final int MAX_MISSES = 3;

    // Alla fiender vi har sett.
    private final ArrayList<EnemyInfo> enemies = new ArrayList<>();
    // Namnet på fienden vi just nu anfaller.
    private String targetName = null;

    // Minne: 1 = framåt, -1 = bakåt. Byts när vi undviker skott.
    private int moveDirection = 1;
    // Minne: fiendens energi förra gången vi såg den.
    private double lastEnemyEnergy = 100;
    // Minne: hur många gånger vi har blivit träffade.
    private int timesHit = 0;
    // Minne: vilken siktmetod vi använder just nu (index i LEAD_FACTORS).
    private int aimMode = 0;
    // Minne: hur många skott i rad som har missat.
    private int missesInRow = 0;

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

        rememberEnemy(e);
        chooseTarget();

        // Vi siktar bara på vårt valda mål, andra fiender sparas bara i listan.
        if (!e.getName().equals(targetName)) {
            return;
        }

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
        double velocity = e.getVelocity() * LEAD_FACTORS[aimMode];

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

    // Sparar fienden i listan, eller uppdaterar den om den redan finns.
    private void rememberEnemy(ScannedRobotEvent e) {
        EnemyInfo enemy = findEnemy(e.getName());
        if (enemy == null) {
            enemies.add(new EnemyInfo(e.getName(), e.getEnergy(), e.getDistance(), getTime()));
        } else {
            enemy.update(e.getEnergy(), e.getDistance(), getTime());
        }
    }

    // Letar upp en fiende i listan med hjälp av namnet. Returnerar null om den saknas.
    private EnemyInfo findEnemy(String name) {
        for (EnemyInfo enemy : enemies) {
            if (enemy.getName().equals(name)) {
                return enemy;
            }
        }
        return null;
    }

    // Väljer den närmaste fienden som mål.
    // Ett nytt mål måste vara klart närmare (100 pixlar), annars byter vi inte hela tiden.
    private void chooseTarget() {
        EnemyInfo current = findEnemy(targetName);
        EnemyInfo closest = null;
        for (EnemyInfo enemy : enemies) {
            boolean freshInfo = getTime() - enemy.getLastSeen() < MAX_INFO_AGE;
            if (freshInfo && (closest == null || enemy.getDistance() < closest.getDistance())) {
                closest = enemy;
            }
        }
        if (closest == null) {
            return;
        }
        if (current == null || closest.getDistance() < current.getDistance() - 100) {
            setTarget(closest);
        }
    }

    // Byter mål och berättar för lagkamraterna vem vi anfaller.
    private void setTarget(EnemyInfo enemy) {
        targetName = enemy.getName();
        lastEnemyEnergy = enemy.getEnergy();
        try {
            broadcastMessage(targetName);
        } catch (IOException ignored) {
            // Om meddelandet inte går fram fortsätter vi ändå att anfalla.
        }
    }

    // En lagkamrat har valt ett mål: vi anfaller samma fiende om vi känner till den.
    @Override
    public void onMessageReceived(MessageEvent e) {
        if (e.getMessage() instanceof String) {
            EnemyInfo enemy = findEnemy((String) e.getMessage());
            if (enemy != null) {
                targetName = enemy.getName();
                lastEnemyEnergy = enemy.getEnergy();
            }
        }
    }

    // En robot har dött: ta bort den från listan och välj nytt mål om det var vårt.
    @Override
    public void onRobotDeath(RobotDeathEvent e) {
        enemies.remove(findEnemy(e.getName()));
        if (e.getName().equals(targetName)) {
            targetName = null;
        }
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
        // Har vi blivit träffade många gånger kör vi längre sträckor, så att vi blir svårare att förutsäga.
        double distance = timesHit > 5 ? 220 : 150;
        setAhead(distance * moveDirection);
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

    // Träff: siktmetoden fungerar, så vi behåller den.
    @Override
    public void onBulletHit(BulletHitEvent e) {
        missesInRow = 0;
    }

    // Miss: efter tre missar i rad byter vi till nästa siktmetod.
    @Override
    public void onBulletMissed(BulletMissedEvent e) {
        missesInRow++;
        if (missesInRow >= MAX_MISSES) {
            aimMode = (aimMode + 1) % LEAD_FACTORS.length;
            missesInRow = 0;
        }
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
