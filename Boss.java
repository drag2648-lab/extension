package ch.epfl.cs107.icmaze.actor.enemies;

import ch.epfl.cs107.icmaze.RandomGenerator;
import ch.epfl.cs107.icmaze.actor.projectiles.WaterProjectile;
import ch.epfl.cs107.icmaze.area.maps.BossArea;
import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.AreaEntity;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.Animation;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.window.Canvas;

import java.util.Collections;
import java.util.List;

/**
 * Ennemi ultime (Boss) du jeu ICMaze.
 */
public class Boss extends AreaEntity {

    private static final int MAX_LIFE = 5;
    private static final float BARRAGE_PERIOD = 2.0f;

    private int currentLife;
    private boolean everHit;
    private boolean isActive;
    private float barrageTimer;
    private final Animation animation;
    private final int areaSize;


    public Boss(Area area, Orientation orientation, DiscreteCoordinates position, int areaSize) {
        super(area, Orientation.DOWN, position);
        this.areaSize = areaSize;
        this.currentLife = MAX_LIFE;
        this.everHit = false;
        this.isActive = false;
        this.barrageTimer = 0f;

        this.animation = new Animation(
                "icmaze/boss",
                4,
                1,
                1,
                this,
                32,
                32,
                8,
                true
        );

        System.out.println("[Boss] Créé à " + position + " (aire: " + areaSize + "x" + areaSize + ")");
    }

    public int getLife() {
        return currentLife;
    }

    public boolean isDead() {
        return currentLife <= 0;
    }

    public boolean hasBeenHit() {
        return everHit;
    }

    public boolean isActive() {
        return isActive;
    }



    /**
     * Inflige des dégâts au Boss.
     */
    public void loseLife(int amount) {
        if (currentLife > 0) {
            currentLife = Math.max(0, currentLife - amount);
            System.out.println("[Boss] Touché ! Vie : " + currentLife + "/" + MAX_LIFE);

            if (isDead()) {
                System.out.println("[Boss] 💀 MORT !");
                if (getOwnerArea() instanceof BossArea) {
                    ((BossArea) getOwnerArea()).onBossDefeated();
                }
            }
        }
    }

    /**
     * Appelé lorsque le Boss est frappé par la pioche.
     */
    public void onPickaxeHit() {
        System.out.println("\n=== BOSS FRAPPÉ PAR LA PIOCHE ===");

        if (!everHit) {

            System.out.println("[Boss] Première frappe - Activation !");
            everHit = true;
            isActive = true;
            teleportToRandomPosition();
            barrageTimer = 0f;
        } else {

            System.out.println("[Boss] Frappe supplémentaire");
            loseLife(1);
            teleportToRandomPosition();
        }

        System.out.println("==============================\n");
    }



    /**
     * Téléporte le Boss à une position prédéfinie.
     */
    private void teleportToRandomPosition() {

        DiscreteCoordinates[] positions = {
                new DiscreteCoordinates(areaSize / 2, 1),
                new DiscreteCoordinates(areaSize / 2, areaSize - 2),
                new DiscreteCoordinates(1, areaSize / 2),
                new DiscreteCoordinates(areaSize - 2, areaSize / 2)
        };

        DiscreteCoordinates current = getCurrentMainCellCoordinates();
        DiscreteCoordinates newPos;


        do {
            newPos = positions[RandomGenerator.rng.nextInt(positions.length)];
        } while (newPos.equals(current));


        getOwnerArea().leaveAreaCells(this, getCurrentCells());


        setCurrentPosition(newPos.toVector());


        getOwnerArea().enterAreaCells(this, getCurrentCells());


        orientate(getOrientationTowardsCenter(newPos));

        System.out.println("[Boss] Téléporté à " + newPos);
        System.out.println("[Boss] Orientation: " + getOrientation());
    }

    /**
     * Retourne l'orientation pour regarder vers le centre.
     */
    private Orientation getOrientationTowardsCenter(DiscreteCoordinates position) {
        int centerX = areaSize / 2;
        int centerY = areaSize / 2;

        if (position.x < centerX) return Orientation.RIGHT;
        if (position.x > centerX) return Orientation.LEFT;
        if (position.y < centerY) return Orientation.UP;
        return Orientation.DOWN;
    }

    /**
     * Met à jour le Boss.
     */
    @Override
    public void update(float deltaTime) {
        if (isDead()) {
            return;
        }

        animation.update(deltaTime);


        if (isActive) {
            barrageTimer += deltaTime;
            if (barrageTimer >= BARRAGE_PERIOD) {
                emitBarrage();
                barrageTimer = 0f;
            }
        }
    }

    /**
     * Émet un barrage de projectiles.
     */
    private void emitBarrage() {
        if (!isActive || isDead()) return;

        System.out.println("\n=== BARRAGE DE PROJECTILES ===");
        System.out.println("[Boss] Position: " + getCurrentMainCellCoordinates());
        System.out.println("[Boss] Direction: " + getOrientation());

        Orientation facing = getOrientation();
        DiscreteCoordinates bossPos = getCurrentMainCellCoordinates();
        DiscreteCoordinates front = bossPos.jump(facing.toVector());

        int gap = RandomGenerator.rng.nextInt(areaSize);
        int projectilesCreated = 0;

        if (facing == Orientation.UP || facing == Orientation.DOWN) {

            System.out.println("[Boss] Barrage HORIZONTAL - Trou à x=" + gap);

            for (int x = 0; x < areaSize; x++) {
                if (x == gap) continue;

                DiscreteCoordinates projPos = new DiscreteCoordinates(x, front.y);
                if (isValidPosition(projPos)) {
                    WaterProjectile projectile = new WaterProjectile(
                            getOwnerArea(),
                            facing,
                            projPos
                    );
                    getOwnerArea().registerActor(projectile);
                    projectilesCreated++;
                }
            }
        } else {

            System.out.println("[Boss] Barrage VERTICAL - Trou à y=" + gap);

            for (int y = 0; y < areaSize; y++) {
                if (y == gap) continue;

                DiscreteCoordinates projPos = new DiscreteCoordinates(front.x, y);
                if (isValidPosition(projPos)) {
                    WaterProjectile projectile = new WaterProjectile(
                            getOwnerArea(),
                            facing,
                            projPos
                    );
                    getOwnerArea().registerActor(projectile);
                    projectilesCreated++;
                }
            }
        }

        System.out.println("[Boss] " + projectilesCreated + " projectiles lancés");
        System.out.println("==============================\n");
    }

    private boolean isValidPosition(DiscreteCoordinates pos) {
        return pos.x >= 0 && pos.x < areaSize &&
                pos.y >= 0 && pos.y < areaSize;
    }

    /**
     * Dessine le Boss.
     */
    @Override
    public void draw(Canvas canvas) {
        if (!isDead()) {
            animation.draw(canvas);
        }
    }



    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        return Collections.singletonList(getCurrentMainCellCoordinates());
    }

    @Override
    public boolean takeCellSpace() {
        return !isDead();
    }

    @Override
    public boolean isCellInteractable() {
        return !isDead();
    }

    @Override
    public boolean isViewInteractable() {
        return !isDead();
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }
}