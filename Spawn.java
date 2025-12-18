package ch.epfl.cs107.icmaze.area.maps;

import ch.epfl.cs107.icmaze.actor.Box;
import ch.epfl.cs107.icmaze.area.ICMazeArea;
import ch.epfl.cs107.icmaze.actor.ICMazePlayer;
import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.actor.Rock;
import ch.epfl.cs107.icmaze.actor.collectable.*;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.signal.logic.Logic;

/**
 * Spawn avec système Logic.
 */
public class Spawn extends ICMazeArea implements Logic {

    private static final int SIZE = 8;
    private static final DiscreteCoordinates PLAYER_SPAWN = new DiscreteCoordinates(5, 7);
    private static final int EXIT_KEY_ID = Integer.MAX_VALUE;

    private ICMazePlayer player;
    private Logic referenceSignal;
    private boolean wasResolved;

    public Spawn() {
        super("icmaze/Spawn", "SmallArea", SIZE);
        this.wasResolved = false;
    }

    public ICMazePlayer getPlayer() {
        return player;
    }

    @Override
    protected void createArea() {
        System.out.println("\n=== CRÉATION SPAWN ===");

        // Joueur
        player = new ICMazePlayer(
                this,
                Orientation.DOWN,
                PLAYER_SPAWN
        );
        registerActor(player);

        // Objets
        Pickaxe pickaxe = new Pickaxe(
                this,
                Orientation.DOWN,
                new DiscreteCoordinates(5, 4)
        );
        registerActor(pickaxe);

        Heart heart = new Heart(
                this,
                new DiscreteCoordinates(4, 5)
        );
        registerActor(heart);

        // Clé pour ouvrir le portail de sortie
        Key key = new Key(
                this,
                Orientation.DOWN,
                new DiscreteCoordinates(6, 5),
                EXIT_KEY_ID
        );
        registerActor(key);

        Rock rock = new Rock(
                this,
                Orientation.DOWN,
                new DiscreteCoordinates(4, 4)
        );
        registerActor(rock);

        Box box = new Box(this, new DiscreteCoordinates(5, 6));
        box.setOpenSignal(Logic.TRUE); // test: toujours ouvrable
        registerActor(box);


        // Portail vers SmallArea - CORRECTION: Position d'arrivée explicite
        addPortal(AreaPortals.E,
                "icmaze/SmallArea[1]",
                new DiscreteCoordinates(1, 4),  // Arrivée dans SmallArea
                EXIT_KEY_ID,
                Portal.State.LOCKED);

        System.out.println("=== SPAWN CRÉÉ ===\n");
    }

    @Override
    public DiscreteCoordinates getPlayerSpawnPosition() {
        return PLAYER_SPAWN;
    }

    // ===== LOGIC =====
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
        System.out.println("[Spawn] Résolution: apparition du trésor !");

        Heart treasure1 = new Heart(this, new DiscreteCoordinates(4, 3));
        Heart treasure2 = new Heart(this, new DiscreteCoordinates(5, 3));
        Heart treasure3 = new Heart(this, new DiscreteCoordinates(6, 3));

        registerActor(treasure1);
        registerActor(treasure2);
        registerActor(treasure3);
    }
}