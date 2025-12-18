package ch.epfl.cs107.icmaze.actor;

import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.AreaEntity;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.engine.actor.Animation;
import ch.epfl.cs107.play.engine.actor.Sprite;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.math.Vector;
import ch.epfl.cs107.play.window.Canvas;

import java.util.List;

public class Rock extends AreaEntity implements Interactable {
    private final Sprite sprite;
    private int healthPoints;
    private boolean isDestroyed;
    private Animation vanishAnimation;
    private boolean isVanishing;

    public Rock(ch.epfl.cs107.play.areagame.area.Area area, Orientation orientation, DiscreteCoordinates position) {
        super(area, orientation, position);
        sprite = new Sprite("rock.2", 1.0f, 1.0f, this);
        healthPoints = 3;  // 3 coups de pioche
        isDestroyed = false;
        isVanishing = false;

        // Animation de disparition (si tu veux l'implémenter)
        // vanishAnimation = new Animation(...);
    }

    public void takeDamage(int damage) {
        if (!isDestroyed && !isVanishing) {
            healthPoints -= damage;
            if (healthPoints <= 0) {
                startVanishAnimation();
            }
        }
    }

    private void startVanishAnimation() {
        isVanishing = true;
        // Ici, tu pourrais démarrer l'animation de disparition
        // vanishAnimation.reset();

        // Pour l'instant, on supprime directement
        getOwnerArea().unregisterActor(this);
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        if (isVanishing && vanishAnimation != null) {
            vanishAnimation.update(deltaTime);
            if (vanishAnimation.isCompleted()) {
                getOwnerArea().unregisterActor(this);
            }
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (!isVanishing) {
            sprite.draw(canvas);
        } else if (vanishAnimation != null) {
            vanishAnimation.draw(canvas);
        }
    }

    @Override
    public boolean takeCellSpace() {
        return !isDestroyed && !isVanishing;
    }

    @Override
    public boolean isViewInteractable() {
        return true;
    }

    @Override
    public boolean isCellInteractable() {
        return true;
    }

    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        return List.of(getCurrentMainCellCoordinates());
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }
}