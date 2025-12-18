package ch.epfl.cs107.icmaze;

import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.actor.enemies.LogMonster;
import ch.epfl.cs107.icmaze.area.ICMazeArea;
import ch.epfl.cs107.icmaze.area.maps.BossArea;
import ch.epfl.cs107.icmaze.area.maps.Spawn;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Générateur procédural de niveaux pour ICMaze.
 *
 * Cette classe permet de générer automatiquement une séquence d'aires
 * connectées entre elles, avec une difficulté croissante.
 *
 * L'algorithme génère un niveau linéaire:
 * 1. Commence par l'aire de départ (Spawn)
 * 2. Ajoute une succession d'aires labyrinthiques
 * 3. Termine par l'aire du Boss (BossArea)
 *
 * Les aires sont placées sans superposition et les connexions
 * sont bidirectionnelles (on peut revenir en arrière).
 */
public final class LevelGenerator {

    // ===== CONSTANTES =====

    /** Générateur de nombres aléatoires */
    private static final Random rng = RandomGenerator.rng;

    /** Directions possibles pour la progression (jamais vers l'arrière/ouest) */
    private static final Orientation[] FORWARD_DIRECTIONS = {
            Orientation.UP,    // Nord
            Orientation.RIGHT, // Est
            Orientation.DOWN   // Sud
    };

    // ===== CONSTRUCTEUR PRIVÉ =====

    /**
     * Constructeur privé pour empêcher l'instanciation.
     * Toutes les méthodes sont statiques.
     */
    private LevelGenerator() {
        // Classe utilitaire non instanciable
    }

    // ===== MÉTHODE PRINCIPALE =====

    /**
     * Génère un niveau linéaire de la longueur spécifiée.
     *
     * Le niveau se compose de:
     * - 1 aire de départ (Spawn)
     * - 'length' aires labyrinthiques de difficulté croissante
     * - 1 aire finale (BossArea)
     *
     * @param game L'instance du jeu (pour la création des aires)
     * @param length Le nombre d'aires labyrinthiques (> 0)
     * @return Un tableau contenant toutes les aires dans l'ordre
     */
    public static ICMazeArea[] generateLine(ICMaze game, int length) {
        // Validation de l'entrée
        if (length < 0) {
            length = 0;
        }

        // Liste pour stocker les aires générées
        List<ICMazeArea> areas = new ArrayList<>();

        // Ensemble pour suivre les positions occupées (éviter superposition)
        Set<String> occupiedPositions = new HashSet<>();

        // Position courante dans le référentiel fictif
        int currentX = 0;
        int currentY = 0;

        // Identifiant de clé courant (incrémenté pour chaque aire)
        int currentKeyId = 1;

        // ===== 1. CRÉER L'AIRE DE DÉPART =====
        Spawn spawn = new Spawn();
        areas.add(spawn);
        occupiedPositions.add(positionKey(currentX, currentY));

        // L'aire précédente (pour les connexions)
        ICMazeArea previousArea = spawn;
        ICMazeArea.AreaPortals previousExitPortal = ICMazeArea.AreaPortals.E;

        // ===== 2. GÉNÉRER LES AIRES LABYRINTHIQUES =====
        for (int i = 0; i < length; i++) {
            // Calculer la progression (0.0 à 1.0)
            double progress = (double) (i + 1) / length;

            // Calculer la difficulté basée sur la progression
            int difficulty = calculateDifficulty(progress);

            // Choisir une direction libre (vers l'avant)
            DirectionResult dirResult = chooseDirection(
                    currentX, currentY, occupiedPositions
            );

            if (dirResult == null) {
                // Aucune direction disponible, arrêter la génération
                System.err.println("[LevelGenerator] Aucune direction disponible à la position ("
                        + currentX + ", " + currentY + ")");
                break;
            }

            // Mettre à jour la position
            currentX = dirResult.newX;
            currentY = dirResult.newY;
            occupiedPositions.add(positionKey(currentX, currentY));

            // Créer la nouvelle aire
            ICMazeArea newArea = createAreaByProgress(progress, currentKeyId, difficulty);
            areas.add(newArea);

            // Déterminer les portails de connexion
            ICMazeArea.AreaPortals entryPortal = getOppositePortal(dirResult.direction);
            ICMazeArea.AreaPortals exitPortal = getExitPortal(dirResult.direction);

            // Connecter les aires
            connectAreas(previousArea, previousExitPortal, newArea, entryPortal, currentKeyId);

            // Préparer l'itération suivante
            previousArea = newArea;
            previousExitPortal = exitPortal;
            currentKeyId++;
        }

        // ===== 3. CRÉER L'AIRE DU BOSS =====
        // Choisir une direction pour le boss
        DirectionResult bossDir = chooseDirection(currentX, currentY, occupiedPositions);
        ICMazeArea.AreaPortals bossEntryPortal = ICMazeArea.AreaPortals.W;

        if (bossDir != null) {
            bossEntryPortal = getOppositePortal(bossDir.direction);
        }

        BossArea bossArea = new BossArea();
        areas.add(bossArea);

        // Connecter la dernière aire au boss
        connectAreas(previousArea, previousExitPortal, bossArea, bossEntryPortal, currentKeyId);

        // Convertir en tableau
        return areas.toArray(new ICMazeArea[0]);
    }

    // ===== MÉTHODES DE CALCUL =====

    /**
     * Calcule la difficulté en fonction de la progression.
     *
     * @param progress La progression (0.0 à 1.0)
     * @return Le niveau de difficulté (constante Difficulty)
     */
    private static int calculateDifficulty(double progress) {
        int difficultyLevel = (int) (progress * 4);

        return switch (difficultyLevel) {
            case 0 -> Difficulty.EASY;
            case 1 -> Difficulty.MEDIUM;
            case 2 -> Difficulty.HARD;
            default -> Difficulty.HARDEST;
        };
    }

    /**
     * Crée une aire labyrinthique basée sur la progression.
     * Plus on avance, plus les grandes aires sont probables.
     *
     * @param progress La progression (0.0 à 1.0)
     * @param keyId L'identifiant de la clé pour cette aire
     * @param difficulty Le niveau de difficulté
     * @return Une nouvelle aire labyrinthique
     */
    private static ICMazeArea createAreaByProgress(double progress, int keyId, int difficulty) {
        double r = rng.nextDouble();

        // Probabilité de LargeArea: progress²
        // Probabilité de MediumArea: progress - progress²
        // Probabilité de SmallArea: 1 - progress

        if (r < progress * progress) {
            return new LargeAreaGenerated(keyId, difficulty);
        }
        if (r < progress) {
            return new MediumAreaGenerated(keyId, difficulty);
        }
        return new SmallAreaGenerated(keyId, difficulty);
    }

    // ===== MÉTHODES DE NAVIGATION =====

    /**
     * Choisit une direction libre parmi les directions "vers l'avant".
     *
     * @param x Position X actuelle
     * @param y Position Y actuelle
     * @param occupied Ensemble des positions déjà occupées
     * @return Le résultat avec la direction et nouvelle position, ou null
     */
    private static DirectionResult chooseDirection(int x, int y, Set<String> occupied) {
        // Mélanger les directions pour plus de variété
        List<Orientation> directions = new ArrayList<>(List.of(FORWARD_DIRECTIONS));
        java.util.Collections.shuffle(directions, rng);

        for (Orientation dir : directions) {
            int newX = x;
            int newY = y;

            switch (dir) {
                case UP -> newY++;
                case DOWN -> newY--;
                case RIGHT -> newX++;
                case LEFT -> newX--;
            }

            // Vérifier si la position est libre
            if (!occupied.contains(positionKey(newX, newY))) {
                return new DirectionResult(dir, newX, newY);
            }
        }

        return null;  // Aucune direction disponible
    }

    /**
     * Retourne le portail d'entrée opposé à une direction de déplacement.
     * Si on se déplace vers le Nord, on entre par le Sud.
     */
    private static ICMazeArea.AreaPortals getOppositePortal(Orientation direction) {
        return switch (direction) {
            case UP -> ICMazeArea.AreaPortals.S;
            case DOWN -> ICMazeArea.AreaPortals.N;
            case RIGHT -> ICMazeArea.AreaPortals.W;
            case LEFT -> ICMazeArea.AreaPortals.E;
        };
    }

    /**
     * Retourne le portail de sortie pour une direction donnée.
     * Favorise la sortie vers l'Est pour un parcours linéaire.
     */
    private static ICMazeArea.AreaPortals getExitPortal(Orientation direction) {
        // Par défaut, on sort vers l'Est
        return ICMazeArea.AreaPortals.E;
    }

    /**
     * Crée une clé de position pour le Set.
     */
    private static String positionKey(int x, int y) {
        return x + "," + y;
    }

    // ===== MÉTHODES DE CONNEXION =====

    /**
     * Connecte deux aires via leurs portails respectifs.
     * La connexion est bidirectionnelle.
     *
     * @param area1 Première aire
     * @param portal1 Portail de sortie de la première aire
     * @param area2 Deuxième aire
     * @param portal2 Portail d'entrée de la deuxième aire
     * @param keyId Identifiant de la clé pour verrouiller
     */
    private static void connectAreas(ICMazeArea area1, ICMazeArea.AreaPortals portal1,
                                     ICMazeArea area2, ICMazeArea.AreaPortals portal2,
                                     int keyId) {

        // Connexion area1 -> area2
        area1.setPortalDestination(
                portal1,
                area2.getTitle(),
                area2.getArrivalPosition(portal2)
        );

        // Connexion area2 -> area1 (retour)
        area2.setPortalDestination(
                portal2,
                area1.getTitle(),
                area1.getArrivalPosition(portal1)
        );

        System.out.println("[LevelGenerator] Connecté: " + area1.getTitle() + ":" + portal1
                + " <-> " + area2.getTitle() + ":" + portal2);
    }

    // ===== CLASSES INTERNES =====

    /**
     * Résultat d'un choix de direction.
     */
    private static class DirectionResult {
        final Orientation direction;
        final int newX;
        final int newY;

        DirectionResult(Orientation direction, int newX, int newY) {
            this.direction = direction;
            this.newX = newX;
            this.newY = newY;
        }
    }

    // ===== AIRES GÉNÉRÉES DYNAMIQUEMENT =====

    /**
     * SmallArea générée dynamiquement avec un identifiant de clé.
     */
    private static class SmallAreaGenerated extends ICMazeArea {
        private final int keyId;
        private final int difficulty;

        SmallAreaGenerated(int keyId, int difficulty) {
            super("icmaze/SmallArea[" + keyId + "]", "SmallArea", 8);
            this.keyId = keyId;
            this.difficulty = difficulty;
        }

        @Override
        protected void createArea() {
            // Portails (seront configurés par le générateur)
            addPortal(AreaPortals.W, "", new DiscreteCoordinates(0, 0),
                    Portal.NO_KEY_ID, Portal.State.OPEN);
            addPortal(AreaPortals.E, "", new DiscreteCoordinates(0, 0),
                    keyId, Portal.State.LOCKED);

            // Générer le labyrinthe
            generateMazeRocks(difficulty);

            // Placer la clé
            placeKeyInMaze(keyId);

            // Générer les ennemis
            generateEnemies(difficulty);
        }

        @Override
        public DiscreteCoordinates getPlayerSpawnPosition() {
            return getArrivalPosition(AreaPortals.W);
        }

        private void placeKeyInMaze(int keyId) {
            List<DiscreteCoordinates> walkable = getWalkableCells();
            if (!walkable.isEmpty()) {
                java.util.Collections.shuffle(walkable, rng);
                registerActor(new ch.epfl.cs107.icmaze.actor.collectable.Key(
                        this, Orientation.DOWN, walkable.get(0), keyId
                ));
            }
        }

        private void generateEnemies(int difficulty) {
            LevelGenerator.generateLogMonsters(this, difficulty, 2);
        }
    }

    /**
     * MediumArea générée dynamiquement.
     */
    private static class MediumAreaGenerated extends ICMazeArea {
        private final int keyId;
        private final int difficulty;

        MediumAreaGenerated(int keyId, int difficulty) {
            super("icmaze/MediumArea[" + keyId + "]", "MediumArea", 16);
            this.keyId = keyId;
            this.difficulty = difficulty;
        }

        @Override
        protected void createArea() {
            addPortal(AreaPortals.W, "", new DiscreteCoordinates(0, 0),
                    Portal.NO_KEY_ID, Portal.State.OPEN);
            addPortal(AreaPortals.E, "", new DiscreteCoordinates(0, 0),
                    keyId, Portal.State.LOCKED);

            generateMazeRocks(difficulty);
            placeKeyInMaze(keyId);
            generateEnemies(difficulty);
        }

        @Override
        public DiscreteCoordinates getPlayerSpawnPosition() {
            return getArrivalPosition(AreaPortals.W);
        }

        private void placeKeyInMaze(int keyId) {
            List<DiscreteCoordinates> walkable = getWalkableCells();
            if (!walkable.isEmpty()) {
                java.util.Collections.shuffle(walkable, rng);
                registerActor(new ch.epfl.cs107.icmaze.actor.collectable.Key(
                        this, Orientation.DOWN, walkable.get(0), keyId
                ));
            }
        }

        private void generateEnemies(int difficulty) {
            LevelGenerator.generateLogMonsters(this, difficulty, 3);
        }
    }

    /**
     * LargeArea générée dynamiquement.
     */
    private static class LargeAreaGenerated extends ICMazeArea {
        private final int keyId;
        private final int difficulty;

        LargeAreaGenerated(int keyId, int difficulty) {
            super("icmaze/LargeArea[" + keyId + "]", "LargeArea", 32);
            this.keyId = keyId;
            this.difficulty = difficulty;
        }

        @Override
        protected void createArea() {
            addPortal(AreaPortals.W, "", new DiscreteCoordinates(0, 0),
                    Portal.NO_KEY_ID, Portal.State.OPEN);
            addPortal(AreaPortals.E, "", new DiscreteCoordinates(0, 0),
                    keyId, Portal.State.LOCKED);

            generateMazeRocks(difficulty);
            placeKeyInMaze(keyId);
            generateEnemies(difficulty);
        }

        @Override
        public DiscreteCoordinates getPlayerSpawnPosition() {
            return getArrivalPosition(AreaPortals.W);
        }

        private void placeKeyInMaze(int keyId) {
            List<DiscreteCoordinates> walkable = getWalkableCells();
            if (!walkable.isEmpty()) {
                java.util.Collections.shuffle(walkable, rng);
                registerActor(new ch.epfl.cs107.icmaze.actor.collectable.Key(
                        this, Orientation.DOWN, walkable.get(0), keyId
                ));
            }
        }

        private void generateEnemies(int difficulty) {
            LevelGenerator.generateLogMonsters(this, difficulty, 4);
        }
    }

    // ===== GÉNÉRATION DES ENNEMIS =====

    /**
     * Génère des monstres troncs dans une aire labyrinthique.
     * Le nombre et l'état initial dépendent de la difficulté.
     *
     * @param area L'aire où placer les monstres
     * @param difficulty Le niveau de difficulté
     * @param maxEnemies Le nombre maximum d'ennemis
     */
    private static void generateLogMonsters(ICMazeArea area, int difficulty, int maxEnemies) {
        List<DiscreteCoordinates> walkable = area.getWalkableCells();
        if (walkable.isEmpty()) {
            return;
        }

        // Calculer le ratio de difficulté
        double diffRatio = Math.min(1.0, (double) Difficulty.HARDEST / difficulty);

        // Mélanger les positions disponibles
        java.util.Collections.shuffle(walkable, rng);

        int enemyCount = 0;
        int posIndex = 1;  // Commencer à 1 pour laisser la position 0 à la clé

        while (enemyCount < maxEnemies && posIndex < walkable.size()) {
            // Décider si on ajoute un ennemi
            if (rng.nextDouble() < 0.25 + 0.60 * diffRatio) {
                DiscreteCoordinates pos = walkable.get(posIndex);

                // Déterminer l'état initial
                ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State initialState =
                        chooseInitialState(diffRatio);

                // Créer le monstre
                ch.epfl.cs107.icmaze.actor.enemies.LogMonster monster =
                        new ch.epfl.cs107.icmaze.actor.enemies.LogMonster(
                                area,
                                Orientation.DOWN,
                                pos,
                                initialState,
                                difficulty
                        );

                area.registerActor(monster);
                enemyCount++;
            }
            posIndex++;
        }

        System.out.println("[LevelGenerator] Créé " + enemyCount + " monstres dans " + area.getTitle());
    }

    /**
     * Choisit l'état initial d'un monstre basé sur le ratio de difficulté.
     */
    private static ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State chooseInitialState(double diffRatio) {
        double pTarget = 0.10 + 0.70 * diffRatio;
        double pRandom = 0.20;
        double pSleeping = 1.0 - pTarget - pRandom;

        double roll = rng.nextDouble();

        if (roll < pSleeping) {
            return ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State.SLEEPING;
        }
        if (roll < pSleeping + pRandom) {
            return ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State.RANDOM_WALKING;
        }
        return ch.epfl.cs107.icmaze.actor.enemies.LogMonster.State.TARGET_WALKING;
    }
}