
package grupp4;

import robocode.*;
import robocode.util.Utils;
import java.awt.Color;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class GUNILLA extends TeamRobot {

    private String target = null;
    private int wallAvoidState = 0;
    private int orbitDirection = 1;
    private int collisionCooldown = 0;

    private Map<String, EnemyInfo> enemies = new HashMap<>();

    public void run() {
        setAdjustGunForRobotTurn(true);
        setAdjustRadarForGunTurn(true);
        setAdjustRadarForRobotTurn(true);

        setBodyColor(Color.MAGENTA);
        setGunColor(Color.MAGENTA);
        setRadarColor(Color.MAGENTA);
        setBulletColor(Color.MAGENTA);
        setScanColor(Color.MAGENTA);

        setTurnRadarRight(Double.POSITIVE_INFINITY);

        while (true) {

            if (collisionCooldown > 0) {
                collisionCooldown--;
            } else if (wallAvoidState == 0) {
                moveAroundNearestEnemy();
            }

            if (wallAvoidState == 1
                    && Math.abs(getTurnRemaining()) < 1) {
                wallAvoidState = 2;
                setAhead(150);
            }

            if (wallAvoidState == 2
                    && getDistanceRemaining() == 0) {
                wallAvoidState = 0;
            }

            execute();
        }
    }

    public void onScannedRobot(ScannedRobotEvent e) {

        if (isTeammate(e.getName())) {
            return;
        }

        double bearing = getHeadingRadians()
                + e.getBearingRadians();

        double enemyX = getX()
                + e.getDistance() * Math.sin(bearing);

        double enemyY = getY()
                + e.getDistance() * Math.cos(bearing);

        EnemyInfo info = new EnemyInfo(
                e.getName(),
                enemyX,
                enemyY,
                e.getHeading(),
                e.getVelocity(),
                e.getEnergy(),
                getTime()
        );

        EnemyInfo.updateEnemy(enemies, info);

        try {
            broadcastMessage(info);
        } catch (IOException ex) {
            // Kunde inte skicka information
        }

        if (target == null) {
            target = e.getName();
        }

        if (e.getName().equals(target)) {
            aimRadar(e);
            aimAndShoot(e);
        }
    }

    public void onMessageReceived(MessageEvent e) {

        Object message = e.getMessage();

        if (message instanceof EnemyInfo) {
            EnemyInfo info = (EnemyInfo) message;
            EnemyInfo.updateEnemy(enemies, info);
        }

        if (message instanceof String) {
            String text = (String) message;

            if (text.startsWith("DEAD:")) {
                String deadName = text.substring(5);

                EnemyInfo.removeEnemy(enemies, deadName);

                if (deadName.equals(target)) {
                    target = null;
                    setTurnRadarRight(Double.POSITIVE_INFINITY);
                }
            }
        }
    }

    public void onRobotDeath(RobotDeathEvent e) {

        String deadName = e.getName();

        EnemyInfo.removeEnemy(enemies, deadName);

        try {
            broadcastMessage("DEAD:" + deadName);
        } catch (IOException ex) {
            // Kunde inte skicka dödsmeddelandet
        }

        if (deadName.equals(target)) {
            target = null;
            setTurnRadarRight(Double.POSITIVE_INFINITY);
        }
    }

    public void onHitRobot(HitRobotEvent e) {

        // Byt cirkelriktning efter kollision
        orbitDirection *= -1;

        // Ge krockmanövern tid att genomföras
        collisionCooldown = 20;

        // Backa undan från roboten
        setBack(120);

        // Sväng bort från roboten
        double turn = e.getBearing() >= 0 ? -90 : 90;

        setTurnRight(turn);
    }

    public void onHitByBullet(HitByBulletEvent e) {

        if (wallAvoidState == 0) {
            orbitDirection *= -1;
            setBack(40);
        }
    }

    public void onHitWall(HitWallEvent e) {

        wallAvoidState = 1;
        orbitDirection *= -1;

        setAhead(0);
        setTurnRight(e.getBearing() + 180);
    }

    private void moveAroundNearestEnemy() {

        EnemyInfo nearest = null;
        double shortestDistance = Double.POSITIVE_INFINITY;

        for (EnemyInfo enemy : enemies.values()) {

            if (getTime() - enemy.getTime() > 10) {
                continue;
            }

            double dx = enemy.getX() - getX();
            double dy = enemy.getY() - getY();

            double distance = Math.hypot(dx, dy);

            if (distance < shortestDistance) {
                shortestDistance = distance;
                nearest = enemy;
            }
        }

        if (nearest == null) {
            return;
        }

        double dx = nearest.getX() - getX();
        double dy = nearest.getY() - getY();

        double angleToEnemy = Math.atan2(dx, dy);

        double angleToMove;

        if (shortestDistance < 200) {

            // För nära: kör bort från fienden
            angleToMove = angleToEnemy + Math.PI;

        } else if (shortestDistance > 300) {

            // För långt bort: närma dig
            angleToMove = angleToEnemy;

        } else {

            // Lagom avstånd: cirkla runt fienden
            angleToMove = angleToEnemy
                    + orbitDirection * Math.PI / 2;
        }

        double turn = Utils.normalRelativeAngle(
                angleToMove - getHeadingRadians());

        setTurnRightRadians(turn);
        setAhead(120);
    }

    private void aimRadar(ScannedRobotEvent e) {

        double radarTurn =
                getHeading() + e.getBearing()
                        - getRadarHeading();

        setTurnRadarRight(
                Utils.normalRelativeAngleDegrees(radarTurn) * 2
        );
    }

    public void aimAndShoot(ScannedRobotEvent e) {

        // Räkna ut motståndarens position
        double bearing = getHeadingRadians()
                + e.getBearingRadians();

        double enemyX = getX()
                + e.getDistance() * Math.sin(bearing);

        double enemyY = getY()
                + e.getDistance() * Math.cos(bearing);

        // Välj skottstyrka
        double distance = e.getDistance();
        double power;

        if (distance < 150) {
            power = 3;
        } else if (distance < 400) {
            power = 2;
        } else {
            power = 1;
        }

        // Beräkna skottets restid
        double bulletSpeed = 20 - 3 * power;
        double time = distance / bulletSpeed;

        // Förutse motståndarens position
        double predictedX = enemyX
                + Math.sin(e.getHeadingRadians())
                * e.getVelocity() * time;

        double predictedY = enemyY
                + Math.cos(e.getHeadingRadians())
                * e.getVelocity() * time;

        // Håll positionen inom spelplanen
        predictedX = Math.max(18, Math.min(
                getBattleFieldWidth() - 18, predictedX));

        predictedY = Math.max(18, Math.min(
                getBattleFieldHeight() - 18, predictedY));

        // Rikta kanonen
        double aimAngle = Math.atan2(
                predictedX - getX(),
                predictedY - getY());

        double gunTurn = Utils.normalRelativeAngle(
                aimAngle - getGunHeadingRadians());

        setTurnGunRightRadians(gunTurn);

        // Skjut när kanonen är riktad rätt
        if (Math.abs(gunTurn) < Math.toRadians(5)
                && getGunHeat() == 0) {

            fire(power);
        }
    }

    public EnemyInfo getEnemyInfo(String name) {
        return enemies.get(name);
    }

    public Map<String, EnemyInfo> getEnemies() {
        return enemies;
    }
}
