package ch.epfl.cs107.icmaze.actor.collectable;

import ch.epfl.cs107.icmaze.area.maps.BossArea;
import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;

public class Key extends ICMazeEquipment {

    private final int keyId;

    public Key(Area area, Orientation orientation,
               DiscreteCoordinates position, int keyId) {
        super(area, orientation, position, "icmaze/key");
        this.keyId = keyId;
    }

    public int getKeyId() {
        return keyId;
    }

    @Override
    public void collect() {
        super.collect();

        // Si c'est la clé du Boss (-1), notifier BossArea
        if (keyId == BossArea.getBossKeyId() && getOwnerArea() instanceof BossArea) {
            ((BossArea) getOwnerArea()).notifyKeyCollected(keyId);
        }
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }
}