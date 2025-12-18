package ch.epfl.cs107.icmaze.area;

import ch.epfl.cs107.icmaze.Difficulty;
import ch.epfl.cs107.icmaze.RandomGenerator;
import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.actor.Rock;
import ch.epfl.cs107.icmaze.actor.collectable.Key;
import ch.epfl.cs107.icmaze.actor.enemies.LogMonster;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.signal.logic.Logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * SmallArea avec système Logic.
 */
public class SmallArea extends ICMazeArea implements Logic {

    public static final int SIZE = 8;
    public static final int EXIT_KEY_ID = 1;
    private static final int MAX_ENEMIES = 2;
    private static final int DEFAULT_DIFFICULTY = Difficulty.EASY;

    private Logic referenceSignal;
    private boolean wasResolved;
    private List<LogMonster> monsters;

    public SmallArea() {
        super("icmaze/SmallArea[1]", "SmallArea", SIZE);
        this.wasResolved = false;
        this.monsters = new ArrayList<>();
    }

    @Override
    protected void createArea() {
        System.out.println("\n=== CRÉATION SMALL AREA ===");

        // Portails - CORRECTION: Positions d'arrivée explicites
        addPortal(AreaPortals.W,
                "icmaze/Spawn",
                new DiscreteCoordinates(6, 4),  // Arrivée dans Spawn
                Portal.NO_KEY_ID,
                Portal.State.OPEN);

        addPortal(AreaPortals.E,
                "icmaze/MediumArea[2]",
                new DiscreteCoordinates(1, 8),  // Arrivée dans MediumArea
                EXIT_KEY_ID,
                Portal.State.LOCKED);

        // Générer labyrinthe
        generateMazeRocks(DEFAULT_DIFFICULTY);

        // Clé
        placeKey();

        // Ennemis
        generateLogMonstersTracked(DEFAULT_DIFFICULTY, MAX_ENEMIES);

        System.out.println("=== SMALL AREA CRÉÉE ===\n");
    }

    private void generateLogMonstersTracked(int difficulty, int maxEnemies) {
        List<DiscreteCoordinates> walkable = getWalkableCells();
        if (walkable.isEmpty()) return;

        double diffRatio = Math.min(1.0, (double) Difficulty.HARDEST / difficulty);
        Collections.shuffle(walkable, RandomGenerator.rng);

        int enemyCount = 0;
        int posIndex = 1;

        while (enemyCount < maxEnemies && posIndex < walkable.size()) {
            if (RandomGenerator.rng.nextDouble() < 0.25 + 0.60 * diffRatio) {
                DiscreteCoordinates pos = walkable.get(posIndex);
                LogMonster.State state = chooseMonsterState(diffRatio);

                LogMonster monster = new LogMonster(
                        this, Orientation.DOWN, pos, state, difficulty
                );

                registerActor(monster);
                monsters.add(monster);
                enemyCount++;
            }
            posIndex++;
        }
    }

    private LogMonster.State chooseMonsterState(double diffRatio) {
        double pTarget = 0.10 + 0.70 * diffRatio;
        double pRandom = 0.20;
        double pSleeping = 1.0 - pTarget - pRandom;

        double roll = RandomGenerator.rng.nextDouble();

        if (roll < pSleeping) {
            return LogMonster.State.SLEEPING;
        }
        if (roll < pSleeping + pRandom) {
            return LogMonster.State.RANDOM_WALKING;
        }
        return LogMonster.State.TARGET_WALKING;
    }

    private void placeKey() {
        List<DiscreteCoordinates> walkableCells = getWalkableCells();
        if (!walkableCells.isEmpty()) {
            Collections.shuffle(walkableCells,
                    new java.util.Random(RandomGenerator.rng.nextLong()));
            DiscreteCoordinates keyPos = walkableCells.get(0);
            Key key = new Key(this, Orientation.DOWN, keyPos, EXIT_KEY_ID);
            registerActor(key);
        }
    }

    @Override
    public DiscreteCoordinates getPlayerSpawnPosition() {
        // Arrivée depuis Spawn (portail Ouest)
        return getArrivalPosition(AreaPortals.W);
    }

    public void setReferenceSignal(Logic signal) {
        this.referenceSignal = signal;
    }

    @Override
    public boolean isOn() {
        return referenceSignal != null && referenceSignal.isOn();
    }

    @Override
    public boolean isOff() {
        return !isOn();
    }

    @Override
    public float getIntensity() {
        return isOn() ? 1.0f : 0.0f;
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);

        if (!wasResolved && isOn()) {
            onResolved();
            wasResolved = true;
        }
    }

    private void onResolved() {
        System.out.println("[SmallArea] Résolution: désactivation des monstres");

        for (LogMonster monster : monsters) {
            monster.forceSleep();
        }
    }
}