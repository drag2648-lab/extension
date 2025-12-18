package ch.epfl.cs107.icmaze.actor;

import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.Sprite;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.math.Vector;
import ch.epfl.cs107.play.window.Canvas;

import java.util.List;

public class Portal extends ICMazeActor implements Interactable {

    public enum State {
        OPEN,
        LOCKED,
        INVISIBLE
    }

    public static final int NO_KEY_ID = Integer.MIN_VALUE;

    private State state;
    private String destinationAreaName;
    private DiscreteCoordinates destinationPosition;
    private final int keyId;

    private final Sprite invisibleSprite;
    private final Sprite lockedSprite;

    public Portal(Area area,
                  Orientation orientation,
                  DiscreteCoordinates position,
                  String destinationAreaName,
                  DiscreteCoordinates destinationPosition,
                  int keyId) {

        super(area, orientation, position);

        System.out.println("[Portal] Creating portal at " + position);
        System.out.println("  Orientation: " + orientation);
        System.out.println("  Initial destination: " + destinationAreaName + " at " + destinationPosition);
        System.out.println("  Key ID: " + keyId);

        this.destinationAreaName = destinationAreaName;
        this.destinationPosition = destinationPosition;
        this.keyId = keyId;

        // Définir l'état initial
        if (keyId == NO_KEY_ID) {
            this.state = State.OPEN;
            System.out.println("  Initial state: OPEN (no key required)");
        } else {
            this.state = State.LOCKED;
            System.out.println("  Initial state: LOCKED (requires key ID " + keyId + ")");
        }

        // Initialiser les sprites
        invisibleSprite = new Sprite(
                "icmaze/invisibleDoor_" + orientation.ordinal(),
                (orientation.ordinal() + 1) % 2 + 1,
                orientation.ordinal() % 2 + 1,
                this
        );

        lockedSprite = new Sprite(
                "icmaze/chained_wood_" + orientation.ordinal(),
                (orientation.ordinal() + 1) % 2 + 1,
                orientation.ordinal() % 2 + 1,
                this
        );

        System.out.println("[Portal] Creation complete\n");
    }

    // Getters
    public String getDestinationAreaName() {
        System.out.println("[Portal] getDestinationAreaName() -> " + destinationAreaName);
        return destinationAreaName;
    }

    public DiscreteCoordinates getDestinationPosition() {
        System.out.println("[Portal] getDestinationPosition() -> " + destinationPosition);
        return destinationPosition;
    }

    public int getKeyId() {
        return keyId;
    }

    public State getState() {
        return state;
    }

    public boolean isOpen() {
        boolean open = state == State.OPEN;
        System.out.println("[Portal] isOpen() -> " + open + " (state: " + state + ")");
        return open;
    }

    public boolean isLocked() {
        return state == State.LOCKED;
    }

    public boolean isInvisible() {
        return state == State.INVISIBLE;
    }

    // Setters
    public void setDestination(String destinationAreaName, DiscreteCoordinates destinationPosition) {
        System.out.println("\n[Portal] setDestination() called:");
        System.out.println("  Old: " + this.destinationAreaName + " at " + this.destinationPosition);
        System.out.println("  New: " + destinationAreaName + " at " + destinationPosition);
        this.destinationAreaName = destinationAreaName;
        this.destinationPosition = destinationPosition;
        System.out.println("[Portal] Destination updated\n");
    }

    // Méthodes pour changer l'état
    public void open() {
        System.out.println("[Portal] Opening portal (was: " + state + ")");
        state = State.OPEN;
    }

    public void lock() {
        System.out.println("[Portal] Locking portal");
        state = State.LOCKED;
    }

    public void setInvisible() {
        System.out.println("[Portal] Making portal invisible");
        state = State.INVISIBLE;
    }

    // Méthodes de l'interface Interactable
    @Override
    public boolean takeCellSpace() {
        boolean blocks = !isOpen();
        System.out.println("[Portal] takeCellSpace() -> " + blocks + " (open: " + isOpen() + ")");
        return blocks;
    }

    @Override
    public boolean isCellInteractable() {
        System.out.println("[Portal] isCellInteractable() -> true");
        return true;
    }

    @Override
    public boolean isViewInteractable() {
        System.out.println("[Portal] isViewInteractable() -> true");
        return true;
    }

    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        DiscreteCoordinates coord = getCurrentMainCellCoordinates();
        List<DiscreteCoordinates> cells = List.of(
                coord,
                coord.jump(new Vector(
                        (getOrientation().ordinal() + 1) % 2,
                        getOrientation().ordinal() % 2
                ))
        );
        System.out.println("[Portal] getCurrentCells() -> " + cells);
        return cells;
    }

    @Override
    public void draw(Canvas canvas) {
        switch (state) {
            case INVISIBLE:
                invisibleSprite.draw(canvas);
                break;
            case LOCKED:
                lockedSprite.draw(canvas);
                break;
            case OPEN:
                // Pas de sprite pour un portail ouvert
                break;
        }
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        System.out.println("[Portal] acceptInteraction() called (cell: " + isCellInteraction + ")");
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }
}