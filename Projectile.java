package ch.epfl.cs107.icmaze.actor.projectiles;

import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.actor.Interactor;
import ch.epfl.cs107.play.areagame.actor.MovableAreaEntity;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.window.Canvas;

import java.util.Collections;
import java.util.List;

/**
 * Classe abstraite représentant un projectile.
 */
public abstract class Projectile extends MovableAreaEntity implements Interactor, Interactable {

    // ===== CONSTANTES =====
    private static final int MOVE_DURATION = 24;

    // ===== ATTRIBUTS =====
    private final int speed;
    private int remainingDistance;
    private boolean stopped;

    // ===== CONSTRUCTEUR =====
    protected Projectile(Area area, Orientation orientation, DiscreteCoordinates position,
                         int speed, int maxDistance) {
        super(area, orientation, position);
        this.speed = Math.max(1, speed);
        this.remainingDistance = Math.max(0, maxDistance);
        this.stopped = false;
    }

    // ===== MÉTHODES PUBLIQUES =====
    public final void stop() {
        stopped = true;
    }

    protected final void destroy() {
        getOwnerArea().unregisterActor(this);
    }

    // ===== MÉTHODES OVERRIDE =====
    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);

        if (stopped || remainingDistance <= 0) {
            destroy();
            return;
        }

        if (!isDisplacementOccurs()) {
            move(Math.max(1, MOVE_DURATION / speed));
            remainingDistance--;
        }
    }

    @Override
    public boolean takeCellSpace() {
        return false;
    }

    @Override
    public boolean isCellInteractable() {
        return true;  // ✅ CORRECTION: Doit être true pour interagir
    }

    @Override
    public boolean isViewInteractable() {
        return false;
    }

    protected final boolean isActive() {
        return !stopped && remainingDistance > 0;
    }

    @Override
    public boolean wantsCellInteraction() {
        return isActive();
    }

    @Override
    public boolean wantsViewInteraction() {
        return false;
    }

    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        return Collections.singletonList(getCurrentMainCellCoordinates());
    }

    @Override
    public List<DiscreteCoordinates> getFieldOfViewCells() {
        return getCurrentCells();
    }

    @Override
    public void interactWith(Interactable other, boolean isCellInteraction) {
        other.acceptInteraction(getInteractionHandler(), isCellInteraction);
    }

    @Override
    public void draw(Canvas canvas) {
        drawProjectile(canvas);
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }

    // ===== MÉTHODES ABSTRAITES =====
    protected abstract void drawProjectile(Canvas canvas);
    protected abstract AreaInteractionVisitor getInteractionHandler();
}