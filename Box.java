package ch.epfl.cs107.icmaze.actor;

import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.AreaEntity;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.Sprite;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.signal.logic.Logic;
import ch.epfl.cs107.play.window.Canvas;

import java.util.Collections;
import java.util.List;

public final class Box extends AreaEntity {

    private final Sprite closedSprite;
    private final Sprite openSprite;

    private Logic openSignal = Logic.FALSE;
    private boolean opened = false;

    public Box(Area area, DiscreteCoordinates position) {
        super(area, Orientation.DOWN, position);
        closedSprite = new Sprite("boxclosed", 1f, 1f, this);
        openSprite   = new Sprite("boxouvertee", 1f, 1f, this);

    }

    public void setOpenSignal(Logic signal) {
        openSignal = (signal == null) ? Logic.FALSE : signal;
    }

    public boolean isOpened() { return opened; }

    /** Appelée par le handler du joueur quand il appuie sur E en face (view interaction). */
    public void tryOpen(ICMazePlayer player) {
        if (opened) return;
        if (!openSignal.isOn()) return;

        opened = true;

        // OPTIONAL: tu peux spawn un item ici si tu veux (Key/Heart/etc.)
        // Exemple:
        // getOwnerArea().registerActor(new Key(getOwnerArea(), getCurrentMainCellCoordinates(), ...));
    }

    @Override
    public void draw(Canvas canvas) {
        (opened ? openSprite : closedSprite).draw(canvas);
    }

    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        return Collections.singletonList(getCurrentMainCellCoordinates());
    }

    @Override
    public boolean takeCellSpace() {
        return true; // mets false si tu veux pouvoir marcher dessus
    }

    @Override
    public boolean isCellInteractable() {
        return false;
    }

    @Override
    public boolean isViewInteractable() {
        return true; // interaction à distance (E)
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }
}


