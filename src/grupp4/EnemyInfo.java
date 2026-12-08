
package grupp4;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

public class EnemyInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private double x;
    private double y;
    private double heading;
    private double velocity;
    private double energy;
    private long time;

    public EnemyInfo(String name, double x, double y,
                     double heading, double velocity,
                     double energy, long time) {

        this.name = name;
        this.x = x;
        this.y = y;
        this.heading = heading;
        this.velocity = velocity;
        this.energy = energy;
        this.time = time;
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

    public double getHeading() {
        return heading;
    }

    public double getVelocity() {
        return velocity;
    }

    public double getEnergy() {
        return energy;
    }

    public long getTime() {
        return time;
    }

    // Gemensam metod för att uppdatera information
    public static void updateEnemy(
            Map<String, EnemyInfo> enemies,
            EnemyInfo newEnemy) {

        EnemyInfo oldEnemy = enemies.get(newEnemy.getName());

        if (oldEnemy == null ||
                newEnemy.getTime() > oldEnemy.getTime()) {

            enemies.put(newEnemy.getName(), newEnemy);
        }
    }

    // Ta bort en fiende
    public static void removeEnemy(
            Map<String, EnemyInfo> enemies,
            String name) {

        enemies.remove(name);
    }
}
