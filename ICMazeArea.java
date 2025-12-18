package ch.epfl.cs107.icmaze.area;

import ch.epfl.cs107.icmaze.Difficulty;
import ch.epfl.cs107.icmaze.MazeGenerator;
import ch.epfl.cs107.icmaze.RandomGenerator;
import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.actor.Rock;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.AreaGraph;
import ch.epfl.cs107.play.engine.actor.Background;
import ch.epfl.cs107.play.engine.actor.Foreground;
import ch.epfl.cs107.play.io.FileSystem;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.math.Vector;
import ch.epfl.cs107.play.window.Canvas;
import ch.epfl.cs107.play.window.Window;

import java.util.*;

public abstract class ICMazeArea extends Area {

    public enum AreaPortals {
        N(Orientation.UP),
        W(Orientation.LEFT),
        S(Orientation.DOWN),
        E(Orientation.RIGHT);

        private final Orientation orientation;

        AreaPortals(Orientation orientation) {
            this.orientation = orientation;
        }

        public Orientation getOrientation() {
            return orientation;
        }

        public Orientation getOppositeOrientation() {
            return orientation.opposite();
        }

        public static AreaPortals getOpposite(AreaPortals portal) {
            return switch (portal) {
                case N -> S;
                case S -> N;
                case E -> W;
                case W -> E;
            };
        }
    }

    public static class PortalInfo {
        public final Portal portal;
        public final String destinationArea;
        public final DiscreteCoordinates destinationPos;

        public PortalInfo(Portal portal, String destinationArea,
                          DiscreteCoordinates destinationPos) {
            this.portal = portal;
            this.destinationArea = destinationArea;
            this.destinationPos = destinationPos;
        }
    }

    // Attributs
    private ICMazeBehavior behavior;
    private final String areaName;
    protected final String gridName;
    protected final int size;
    private final Map<AreaPortals, PortalInfo> portals;
    private AreaGraph areaGraph;
    protected List<DiscreteCoordinates> walkableCells;

    public ICMazeArea(String areaName, String gridName, int size) {
        this.areaName = areaName;
        this.gridName = gridName;
        this.size = size;
        this.portals = new EnumMap<>(AreaPortals.class);
        this.walkableCells = new ArrayList<>();
        this.areaGraph = new AreaGraph();

        System.out.println("\n[ICMazeArea] Created: " + areaName);
        System.out.println("  Grid: " + gridName);
        System.out.println("  Size: " + size);
    }

    @Override
    public String getTitle() {
        return areaName;
    }

    @Override
    public float getCameraScaleFactor() {
        switch (size) {
            case 8:
                return 18f;
            case 16:
                return 26f;
            case 32:
                return 36f;
            default:
                return 10f;
        }
    }

    @Override
    public boolean begin(Window window, FileSystem fileSystem) {
        System.out.println("\n[ICMazeArea] begin() for: " + areaName);
        if (super.begin(window, fileSystem)) {
            behavior = new ICMazeBehavior(window, gridName);
            setBehavior(behavior);
            registerActor(new Background(this, gridName));
            registerActor(new Foreground(this));
            createArea();
            System.out.println("[ICMazeArea] " + areaName + " initialized successfully\n");
            return true;
        }
        System.err.println("[ICMazeArea] ERROR: Failed to begin area: " + areaName);
        return false;
    }

    protected abstract void createArea();
    public abstract DiscreteCoordinates getPlayerSpawnPosition();

    public void addPortal(AreaPortals portalType,
                          String destinationArea,
                          DiscreteCoordinates destinationPos,
                          int keyId,
                          Portal.State initialState) {

        System.out.println("\n[ICMazeArea] addPortal() in " + areaName);
        System.out.println("  Type: " + portalType);

        DiscreteCoordinates position = getPortalPosition(portalType);
        Orientation portalOrientation = portalType.getOppositeOrientation();

        Portal portal = new Portal(this, portalOrientation, position,
                destinationArea, destinationPos, keyId);

        if (initialState == Portal.State.LOCKED) {
            portal.lock();
        } else if (initialState == Portal.State.INVISIBLE) {
            portal.setInvisible();
        } else if (initialState == Portal.State.OPEN) {
            portal.open();
        }

        registerActor(portal);
        portals.put(portalType, new PortalInfo(portal, destinationArea, destinationPos));

        System.out.println("[ICMazeArea] Portal " + portalType + " added successfully\n");
    }

    public PortalInfo getPortalInfo(AreaPortals portalType) {
        return portals.get(portalType);
    }

    public void setPortalDestination(AreaPortals portalType,
                                     String destinationArea,
                                     DiscreteCoordinates destinationPos) {

        System.out.println("\n[ICMazeArea] setPortalDestination() in " + areaName);
        System.out.println("  Portal type: " + portalType);
        System.out.println("  New destination: " + destinationArea);
        System.out.println("  New position: " + destinationPos);

        PortalInfo info = portals.get(portalType);
        if (info != null && info.portal != null) {
            System.out.println("  Portal found, updating destination...");
            info.portal.setDestination(destinationArea, destinationPos);
            System.out.println("[ICMazeArea] Portal destination updated successfully\n");
        } else {
            System.err.println("[ICMazeArea] ERROR: No portal found for type " + portalType);
            System.err.println("  Available portals: " + portals.keySet());
            System.out.println();
        }
    }

    public DiscreteCoordinates getPortalPosition(AreaPortals portalType) {
        return switch (portalType) {
            case N -> new DiscreteCoordinates(size / 2, size + 1);
            case S -> new DiscreteCoordinates(size / 2, 0);
            case W -> new DiscreteCoordinates(0, size / 2);
            case E -> new DiscreteCoordinates(size + 1, size / 2);
        };
    }

    public DiscreteCoordinates getArrivalPosition(AreaPortals portalType) {
        return switch (portalType) {
            case N -> new DiscreteCoordinates(size / 2 + 1, size);
            case S -> new DiscreteCoordinates(size / 2 + 1, 1);
            case W -> new DiscreteCoordinates(1, size / 2 + 1);
            case E -> new DiscreteCoordinates(size, size / 2 + 1);
        };
    }

    public AreaGraph getAreaGraph() {
        return areaGraph;
    }

    private void addNodeToGraph(DiscreteCoordinates position) {
        if (areaGraph != null && !areaGraph.nodeExists(position)) {
            areaGraph.addNode(position, true, true, true, true);
        }
    }

    public void generateMazeRocks(int difficulty) {
        System.out.println("\n[ICMazeArea] generateMazeRocks() in " + areaName);
        System.out.println("  Difficulty: " + difficulty);
        System.out.println("  Area size: " + size + "x" + size);

        if (difficulty < Difficulty.HARDEST) difficulty = Difficulty.HARDEST;
        if (difficulty > Difficulty.EASIEST) difficulty = Difficulty.EASIEST;

        // Générer avec une seed unique basée sur le nom de l'aire
        long seed = areaName.hashCode() + System.nanoTime();
        System.out.println("  Using unique seed: " + seed);

        // Sauvegarder et créer un nouveau Random
        Random oldRandom = RandomGenerator.rng;
        RandomGenerator.rng = new Random(seed);

        int[][] maze = MazeGenerator.createMaze(size, size, difficulty);

        // Restaurer
        RandomGenerator.rng = oldRandom;

        // NOUVEAU : Forcer les bordures à être des murs (sauf aux portails)
        forceBorderWalls(maze);

        walkableCells.clear();
        areaGraph = new AreaGraph();

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                DiscreteCoordinates pos = new DiscreteCoordinates(x, y);

                if (maze[y][x] == 0) {
                    walkableCells.add(pos);
                } else if (maze[y][x] == 1 && isPortalPosition(pos)) {
                    walkableCells.add(pos);
                }
            }
        }

        System.out.println("  Walkable cells: " + walkableCells.size());

        for (DiscreteCoordinates pos : walkableCells) {
            addNodeToGraph(pos);
        }

        int rockCount = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                DiscreteCoordinates pos = new DiscreteCoordinates(x, y);

                if (maze[y][x] == 1 && !isPortalPosition(pos)) {
                    registerActor(new Rock(this, Orientation.DOWN, pos));
                    rockCount++;
                }
            }
        }

        System.out.println("  Rocks placed: " + rockCount);
        MazeGenerator.printMaze(maze, null, null);
        System.out.println("[ICMazeArea] Maze generation complete\n");
    }

    /**
     * Force les bordures du labyrinthe à être des murs, sauf aux positions des portails.
     * Cela garantit qu'il n'y a pas de trous dans les bordures.
     */
    private void forceBorderWalls(int[][] maze) {
        int height = maze.length;
        int width = maze[0].length;

        // Bordure supérieure (y = height - 1)
        for (int x = 0; x < width; x++) {
            DiscreteCoordinates pos = new DiscreteCoordinates(x, height - 1);
            if (!isPortalPosition(pos)) {
                maze[height - 1][x] = 1;
            }
        }

        // Bordure inférieure (y = 0)
        for (int x = 0; x < width; x++) {
            DiscreteCoordinates pos = new DiscreteCoordinates(x, 0);
            if (!isPortalPosition(pos)) {
                maze[0][x] = 1;
            }
        }

        // Bordure gauche (x = 0)
        for (int y = 0; y < height; y++) {
            DiscreteCoordinates pos = new DiscreteCoordinates(0, y);
            if (!isPortalPosition(pos)) {
                maze[y][0] = 1;
            }
        }

        // Bordure droite (x = width - 1)
        for (int y = 0; y < height; y++) {
            DiscreteCoordinates pos = new DiscreteCoordinates(width - 1, y);
            if (!isPortalPosition(pos)) {
                maze[y][width - 1] = 1;
            }
        }

        System.out.println("  Border walls forced (except at portal positions)");
    }

    private boolean isPortalPosition(DiscreteCoordinates pos) {
        for (AreaPortals portal : AreaPortals.values()) {
            if (getPortalPosition(portal).equals(pos)) {
                return true;
            }
        }
        return false;
    }

    public List<DiscreteCoordinates> getWalkableCells() {
        return new ArrayList<>(walkableCells);
    }

    public DiscreteCoordinates getRandomWalkableCell(Random random) {
        if (walkableCells.isEmpty()) {
            return new DiscreteCoordinates(size / 2, size / 2);
        }
        return walkableCells.get(random.nextInt(walkableCells.size()));
    }

    public int getSize() {
        return size;
    }

    public String getGridName() {
        return gridName;
    }

    public ICMazeBehavior getBehavior() {
        return behavior;
    }

    // ===== GÉNÉRATION DES ENNEMIS =====

    /**
     * Génère des monstres troncs dans le labyrinthe.
     * Le nombre et l'état initial dépendent de la difficulté.
     *
     * @param difficulty Le niveau de difficulté
     * @param maxEnemies Le nombre maximum d'ennemis
     */
    protected void generateLogMonsters(int difficulty, int maxEnemies) {
        if (walkableCells.isEmpty()) {
            return;
        }

        System.out.println("[ICMazeArea] Génération d'ennemis pour " + areaName);

        // Calculer le ratio de difficulté
        double diffRatio = Math.min(1.0, (double) difficulty / Difficulty.HARDEST);

        // Copier et mélanger les positions
        List<DiscreteCoordinates> positions = new ArrayList<>(walkableCells);
        Collections.shuffle(positions, RandomGenerator.rng);

        int enemyCount = 0;
        int posIndex = 1;  // Laisser la position 0 pour la clé

        while (enemyCount < maxEnemies && posIndex < positions.size()) {
            // Probabilité d'ajouter un ennemi
            if (RandomGenerator.rng.nextDouble() < 0.25 + 0.60 * diffRatio) {
                DiscreteCoordinates pos = positions.get(posIndex);

                // Choisir l'état initial
                ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State state = chooseMonsterState(diffRatio);

                // Créer le monstre
                ch.epfl.cs107.icmaze.actor.enemies.LogMonster monster =
                        new ch.epfl.cs107.icmaze.actor.enemies.LogMonster(
                                this, Orientation.DOWN, pos, state, difficulty
                        );

                registerActor(monster);
                enemyCount++;
            }
            posIndex++;
        }

        System.out.println("  Monstres créés: " + enemyCount);
    }

    /**
     * Choisit l'état initial d'un monstre selon la difficulté.
     */
    private ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State chooseMonsterState(double diffRatio) {
        double pTarget = 0.10 + 0.70 * diffRatio;
        double pRandom = 0.20;
        double pSleeping = 1.0 - pTarget - pRandom;

        double roll = RandomGenerator.rng.nextDouble();

        if (roll < pSleeping) {
            return ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State.SLEEPING;
        }
        if (roll < pSleeping + pRandom) {
            return ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State.RANDOM_WALKING;
        }
        return ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State.TARGET_WALKING;
    }
}