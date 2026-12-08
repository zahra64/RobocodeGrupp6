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
    // Under den här kanonvärmen låser vi radarn på målet.
    private static final double RADAR_LOCK_HEAT = 0.5;
    // En lagkamrats position används bara om vi har sett den de senaste turerna.
    private static final long MAX_TEAMMATE_AGE = 20;
    // Så många pixlar åt sidan räknas som "i vägen" för kulan.
    private static final double SAFE_WIDTH = 40;
    // Äldre information än så här används inte för att räkna ut hur fienden svänger.
    private static final long MAX_TURN_INFO_AGE = 8;

    // Lagkamrater vi har sett, så att vi inte skjuter när de står i vägen.
    private final ArrayList<TeammateInfo> teammates = new ArrayList<>();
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
        // Fiendens absoluta vinkel på planen = vår riktning + fiendens relativa vinkel.
        double enemyAngle = getHeadingRadians() + e.getBearingRadians();

        // Skjut aldrig på lagkamrater. Vi sparar bara var de är.
        if (isTeammate(e.getName())) {
            rememberTeammate(e.getName(), enemyAngle, e.getDistance());
            return;
        }

        // Måste räknas ut innan rememberEnemy skriver över den gamla riktningen.
        double turnRate = enemyTurnRate(e);
        rememberEnemy(e);
        chooseTarget();

        // Vi siktar bara på vårt valda mål, andra fiender sparas bara i listan.
        if (!e.getName().equals(targetName)) {
            return;
        }

        if (shouldLockRadar()) {
            lockRadarOn(enemyAngle);
        } else {
            // Kanonen är varm och vi kan ändå inte skjuta: snurra radarn och se alla fiender.
            setTurnRadarRightRadians(Double.POSITIVE_INFINITY);
        }

        if (enemyJustFired(e.getEnergy())) {
            moveDirection = -moveDirection;
        }
        moveAround(e.getBearing());

        double power = choosePower(e.getDistance(), e.getEnergy());
        double aimAngle = predictAimAngle(e, enemyAngle, power, turnRate);

        // Vrid kanonen kortaste vägen mot den förutsagda punkten.
        setTurnGunRightRadians(Utils.normalRelativeAngle(aimAngle - getGunHeadingRadians()));

        // Skjut bara när kanonen är sval och riktad så nära att kulan träffar.
        // En robot är 36 pixlar bred, så tillåtet fel är vinkeln till halva bredden (18).
        double allowedError = Math.atan(18 / e.getDistance());
        if (getGunHeat() == 0 && power >= 0.1 && Math.abs(getGunTurnRemainingRadians()) < allowedError
                && !isTeammateInTheWay(e.getDistance())) {
            setFire(power);
        }
    }

    // Skottstyrka beror på avståndet: nära = starkt skott, långt bort = svagt men snabbt.
    private double choosePower(double distance, double enemyEnergy) {
        double power;
        if (distance < 150) {
            power = 3;
        } else if (distance < 400) {
            power = 2;
        } else {
            power = 1;
        }
        // Med lite egen energi sparar vi energi och skjuter svagt.
        if (getEnergy() < 15) {
            power = Math.min(power, 1);
        }
        // Skjut inte starkare än vad som behövs för att döda fienden.
        power = Math.min(power, powerToKill(enemyEnergy));
        // Skjut aldrig bort all egen energi, då blir roboten avstängd.
        power = Math.min(power, getEnergy() - 0.1);
        return power;
    }

    // Räknar ut styrkan som precis dödar en fiende med så här mycket energi.
    // Skada = 4 * styrka, plus 2 * (styrka - 1) om styrkan är över 1.
    private double powerToKill(double enemyEnergy) {
        double power;
        if (enemyEnergy <= 4) {
            power = enemyEnergy / 4;
        } else {
            power = (enemyEnergy + 2) / 6;
        }
        // Lite extra marginal, och aldrig under spelets minsta styrka 0.1.
        return Math.max(0.1, power + 0.05);
    }

    // Hur mycket fienden svänger per tur (radianer), jämfört med förra gången vi såg den.
    // Returnerar 0 om vi inte har sett fienden nyligen.
    private double enemyTurnRate(ScannedRobotEvent e) {
        EnemyInfo enemy = findEnemy(e.getName());
        if (enemy == null) {
            return 0;
        }
        long turnsPassed = getTime() - enemy.getLastSeen();
        if (turnsPassed < 1 || turnsPassed > MAX_TURN_INFO_AGE) {
            return 0;
        }
        return Utils.normalRelativeAngle(e.getHeadingRadians() - enemy.getHeading()) / turnsPassed;
    }

    // Förutsäger var fienden kommer att vara när kulan når fram,
    // om fienden fortsätter i samma fart och svänger lika mycket varje tur.
    // Svänger fienden inte (turnRate = 0) blir det en rak linje.
    private double predictAimAngle(ScannedRobotEvent e, double enemyAngle, double power, double turnRate) {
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
            heading += turnRate;
            // Fienden kan inte åka genom väggen.
            enemyX = Math.max(18, Math.min(getBattleFieldWidth() - 18, enemyX));
            enemyY = Math.max(18, Math.min(getBattleFieldHeight() - 18, enemyY));
        }
        return Math.atan2(enemyX - getX(), enemyY - getY());
    }

    // Sparar var lagkamraten är på planen, eller uppdaterar om den redan finns i listan.
    private void rememberTeammate(String name, double angle, double distance) {
        double x = getX() + distance * Math.sin(angle);
        double y = getY() + distance * Math.cos(angle);
        for (TeammateInfo mate : teammates) {
            if (mate.getName().equals(name)) {
                mate.update(x, y, getTime());
                return;
            }
        }
        teammates.add(new TeammateInfo(name, x, y, getTime()));
    }

    // Sant om en lagkamrat står mellan oss och fienden, nära kanonens riktning.
    private boolean isTeammateInTheWay(double enemyDistance) {
        for (TeammateInfo mate : teammates) {
            double distance = Math.hypot(mate.getX() - getX(), mate.getY() - getY());
            boolean freshInfo = getTime() - mate.getLastSeen() < MAX_TEAMMATE_AGE;
            // Lagkamrater bakom fienden eller med gammal position räknas inte.
            if (!freshInfo || distance > enemyDistance) {
                continue;
            }
            double angle = Math.atan2(mate.getX() - getX(), mate.getY() - getY());
            double difference = Math.abs(Utils.normalRelativeAngle(angle - getGunHeadingRadians()));
            if (difference < Math.atan(SAFE_WIDTH / distance)) {
                return true;
            }
        }
        return false;
    }

    // Sparar fienden i listan, eller uppdaterar den om den redan finns.
    private void rememberEnemy(ScannedRobotEvent e) {
        EnemyInfo enemy = findEnemy(e.getName());
        if (enemy == null) {
            enemies.add(new EnemyInfo(e.getName(), e.getEnergy(), e.getDistance(), e.getHeadingRadians(), getTime()));
        } else {
            enemy.update(e.getEnergy(), e.getDistance(), e.getHeadingRadians(), getTime());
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
        // Är det en lagkamrat som dog tar vi bort den ur lagkamratslistan.
        for (int i = 0; i < teammates.size(); i++) {
            if (teammates.get(i).getName().equals(e.getName())) {
                teammates.remove(i);
                break;
            }
        }
        if (e.getName().equals(targetName)) {
            targetName = null;
        }
    }

    // Låser radarn när bara en fiende finns kvar, eller när kanonen snart är sval.
    // Kanonen svalnar 0.1 per tur, så 0.5 betyder ungefär fem turer före skottet.
    private boolean shouldLockRadar() {
        return enemies.size() <= 1 || getGunHeat() < RADAR_LOCK_HEAT;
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
