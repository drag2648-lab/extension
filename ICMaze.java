package ch.epfl.cs107.icmaze;

import ch.epfl.cs107.icmaze.actor.ICMazePlayer;
import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.area.ICMazeArea;
import ch.epfl.cs107.icmaze.area.LargeArea;
import ch.epfl.cs107.icmaze.area.MediumArea;
import ch.epfl.cs107.icmaze.area.SmallArea;
import ch.epfl.cs107.icmaze.area.maps.BossArea;
import ch.epfl.cs107.icmaze.area.maps.Spawn;
import ch.epfl.cs107.play.areagame.AreaGame;
import ch.epfl.cs107.play.io.FileSystem;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.window.Keyboard;
import ch.epfl.cs107.play.window.Window;

public class ICMaze extends AreaGame {

    private ICMazePlayer player;

    @Override
    public String getTitle() {
        return "ICMaze";
    }

    @Override
    public boolean begin(Window window, FileSystem fileSystem) {
        System.out.println("=== STARTING ICMAZE ===");

        if (super.begin(window, fileSystem)) {
            // Créer les aires
            Spawn spawn = new Spawn();
            SmallArea smallArea = new SmallArea();
            MediumArea mediumArea = new MediumArea();
            LargeArea largeArea = new LargeArea();
            BossArea bossArea = new BossArea();

            // Connecter les signaux logiques
            spawn.setReferenceSignal(bossArea);
            smallArea.setReferenceSignal(bossArea);
            mediumArea.setReferenceSignal(bossArea);
            largeArea.setReferenceSignal(bossArea);

            System.out.println("[ICMaze] Signaux logiques connectés");

            // Ajouter les aires
            addArea(spawn);
            addArea(smallArea);
            addArea(mediumArea);
            addArea(largeArea);
            addArea(bossArea);

            // Connecter les aires via portails
            connectAreas(spawn, smallArea, mediumArea, largeArea, bossArea);

            // Démarrer dans le Spawn
            setCurrentArea("icmaze/Spawn", true);
            player = spawn.getPlayer();

            System.out.println("=== ICMAZE STARTED ===\n");
            return true;
        }
        return false;
    }

    private void connectAreas(Spawn spawn, SmallArea smallArea,
                              MediumArea mediumArea, LargeArea largeArea,
                              BossArea bossArea) {

        System.out.println("\n=== CONNECTING AREAS ===");

        // Spawn <-> SmallArea
        spawn.setPortalDestination(ICMazeArea.AreaPortals.E,
                "icmaze/SmallArea[1]",
                new DiscreteCoordinates(1, 4));

        smallArea.setPortalDestination(ICMazeArea.AreaPortals.W,
                "icmaze/Spawn",
                new DiscreteCoordinates(6, 4));

        // SmallArea <-> MediumArea
        smallArea.setPortalDestination(ICMazeArea.AreaPortals.E,
                "icmaze/MediumArea[2]",
                new DiscreteCoordinates(1, 8));

        mediumArea.setPortalDestination(ICMazeArea.AreaPortals.W,
                "icmaze/SmallArea[1]",
                new DiscreteCoordinates(14, 8));

        // MediumArea <-> LargeArea
        mediumArea.setPortalDestination(ICMazeArea.AreaPortals.E,
                "icmaze/LargeArea[3]",
                new DiscreteCoordinates(1, 16));

        largeArea.setPortalDestination(ICMazeArea.AreaPortals.W,
                "icmaze/MediumArea[2]",
                new DiscreteCoordinates(30, 16));

        // LargeArea <-> BossArea
        largeArea.setPortalDestination(ICMazeArea.AreaPortals.E,
                "icmaze/Boss",
                new DiscreteCoordinates(1, 4));

        bossArea.setPortalDestination(ICMazeArea.AreaPortals.W,
                "icmaze/LargeArea[3]",
                new DiscreteCoordinates(30, 16));

        System.out.println("=== ALL AREAS CONNECTED ===\n");
    }

    @Override
    public void update(float deltaTime) {
        Keyboard keyboard = getWindow().getKeyboard();

        // Reset manuel du jeu
        if (keyboard.get(KeyBindings.RESET_GAME).isPressed()) {
            System.out.println("[ICMaze] Reset manuel du jeu");
            restartGame();
            return;
        }

        super.update(deltaTime);

        // Gestion de la mort du joueur
        if (player != null && player.isDead() && player.needsReset()) {
            System.out.println("\n=== JOUEUR MORT - RÉINITIALISATION ===");
            handlePlayerDeath();
            return;
        }

        // Récupérer le joueur si nécessaire
        if (player == null && getCurrentArea() instanceof Spawn spawn) {
            player = spawn.getPlayer();
            if (player != null) {
                System.out.println("[ICMaze] Joueur récupéré depuis le Spawn");
            }
        }

        // Transition via portail
        if (player != null) {
            Portal portal = player.getPortalToEnter();
            if (portal != null && portal.isOpen()) {
                handlePortalTransition(portal);
            }
        }
    }

    /**
     * Gère la transition du joueur à travers un portail.
     */
    private void handlePortalTransition(Portal portal) {
        System.out.println("\n=== TRANSITION ===");
        System.out.println("From: " + getCurrentArea().getTitle());
        System.out.println("To: " + portal.getDestinationAreaName());

        try {
            // Obtenir les informations de destination
            String destinationAreaName = portal.getDestinationAreaName();
            ch.epfl.cs107.play.math.DiscreteCoordinates arrivalPos = portal.getDestinationPosition();

            // CORRECTION: Vérifier si la position est valide
            if (arrivalPos == null) {
                System.err.println("[ICMaze] ERREUR: Position d'arrivée null pour " + destinationAreaName);
                player.clearPortalToEnter();
                return;
            }

            System.out.println("Arrival position: " + arrivalPos);

            // Quitter l'aire actuelle
            player.leaveArea();

            // Changer d'aire
            setCurrentArea(destinationAreaName, false);

            // Entrer dans la nouvelle aire
            ICMazeArea newArea = (ICMazeArea) getCurrentArea();

            player.enterArea(newArea, arrivalPos);
            newArea.setViewCandidate(player);

            // Réinitialiser l'inventaire si on retourne au Spawn
            if (destinationAreaName.equals("icmaze/Spawn")) {
                player.clearKeys();
                player.setHasPickaxe(false);
                player.resetHealth();
                System.out.println("[ICMaze] Inventaire réinitialisé dans le Spawn");
            }

            player.clearPortalToEnter();

            System.out.println("Success! Player in: " + newArea.getTitle());
            System.out.println("Player at: " + player.getCurrentMainCellCoordinates());
            System.out.println("==================\n");

        } catch (Exception e) {
            System.err.println("Transition error: " + e.getMessage());
            e.printStackTrace();
            if (player != null) {
                player.clearPortalToEnter();
            }
        }
    }

    /**
     * Gère la mort du joueur en réinitialisant le jeu.
     */
    private void handlePlayerDeath() {
        System.out.println("[ICMaze] Joueur mort - réinitialisation complète...");

        // Réinitialiser le joueur
        player.resetPlayer();

        // Retourner au Spawn
        setCurrentArea("icmaze/Spawn", true);

        // Récupérer le joueur depuis le Spawn
        if (getCurrentArea() instanceof Spawn spawnArea) {
            player = spawnArea.getPlayer();

            if (player != null) {
                player.resetHealth();
                player.clearKeys();
                player.setHasPickaxe(false);
                player.setState(ICMazePlayer.State.IDLE);
                System.out.println("[ICMaze] Joueur réinitialisé et placé dans le Spawn");
            }
        }

        System.out.println("=== RÉINITIALISATION TERMINÉE ===\n");
    }

    /**
     * Redémarre complètement le jeu.
     */
    private void restartGame() {
        System.out.println("\n=== REDÉMARRAGE DU JEU ===");

        end();
        player = null;

        begin(getWindow(), getFileSystem());

        System.out.println("=== JEU REDÉMARRÉ ===\n");
    }

    public ICMazePlayer getPlayer() {
        return player;
    }
}