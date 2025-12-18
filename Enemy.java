package ch.epfl.cs107.icmaze.actor.enemies;

import ch.epfl.cs107.icmaze.actor.util.Cooldown;
import ch.epfl.cs107.icmaze.actor.Health;
import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.actor.Interactor;
import ch.epfl.cs107.play.areagame.actor.MovableAreaEntity;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.Animation;
import ch.epfl.cs107.play.engine.actor.Sprite;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.math.Vector;
import ch.epfl.cs107.play.window.Canvas;

import java.util.Collections;
import java.util.List;

public abstract class Enemy extends MovableAreaEntity implements Interactor, Interactable {

    private static final int VANISH_ANIMATION_DURATION = 24;
    private static final float IMMUNITY_DURATION = 0.5f;

    private int healthPoints;
    private Health healthBar;
    private boolean isDying;
    private boolean isDead;
    private Animation vanishAnimation;
    private Cooldown immunityCooldown;
    private boolean isImmune;
    private int immunityBlinkCounter;

    public Enemy(Area area, Orientation orientation, DiscreteCoordinates position) {
        super(area, orientation, position);

        this.healthPoints = getMaxHealthPoints();
        this.healthBar = new Health(
                this,
                ch.epfl.cs107.play.math.Transform.I.translated(0, 1.75f),
                getMaxHealthPoints(),
                false
        );

        this.isDying = false;
        this.isDead = false;
        this.isImmune = false;
        this.immunityBlinkCounter = 0;

        this.immunityCooldown = new Cooldown(IMMUNITY_DURATION);
        createVanishAnimation();
    }

    public abstract int getMaxHealthPoints();

    public void takeDamage(int damage) {
        if (isImmune || isDying || isDead) {
            return;
        }

        healthPoints -= damage;
        healthBar.decrease(damage);

        isImmune = true;
        immunityCooldown.reset();

        if (healthPoints <= 0) {
            startDying();
        }
    }

    private void startDying() {
        isDying = true;
        if (vanishAnimation != null) {
            vanishAnimation.reset();
        }
    }

    private void createVanishAnimation() {
        vanishAnimation = new Animation(
                VANISH_ANIMATION_DURATION / 7,
                Sprite.extractSprites(
                        "icmaze/vanish",
                        7,
                        2, 2,
                        this,
                        new Vector(-0.5f, 0f),
                        32, 32
                ),
                false
        );
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);

        if (isImmune) {
            immunityBlinkCounter++;
            if (immunityCooldown.ready(deltaTime)) {
                isImmune = false;
                immunityBlinkCounter = 0;
            }
        }

        if (isDying) {
            vanishAnimation.update(deltaTime);
            if (vanishAnimation.isCompleted()) {
                isDead = true;
                getOwnerArea().unregisterActor(this);
            }
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (isDying) {
            vanishAnimation.draw(canvas);
            return;
        }

        if (isImmune && immunityBlinkCounter % 2 == 0) {
            return;
        }

        drawEnemy(canvas);

        if (!isImmune && healthPoints > 0) {
            healthBar.draw(canvas);
        }
    }

    protected abstract void drawEnemy(Canvas canvas);

    @Override
    public boolean takeCellSpace() {
        return !isDead && !isDying;
    }

    @Override
    public boolean isCellInteractable() {
        return true;
    }

    @Override
    public boolean isViewInteractable() {
        return true;
    }

    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        return Collections.singletonList(getCurrentMainCellCoordinates());
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }

    @Override
    public List<DiscreteCoordinates> getFieldOfViewCells() {
        return getCurrentCells();
    }

    @Override
    public boolean wantsCellInteraction() {
        return false;
    }

    @Override
    public boolean wantsViewInteraction() {
        return false;
    }

    @Override
    public void interactWith(Interactable other, boolean isCellInteraction) {
        // Par défaut, ne fait rien
    }

    public int getHealthPoints() {
        return healthPoints;
    }

    public boolean isDead() {
        return isDead;
    }

    public boolean isDying() {
        return isDying;
    }

    public boolean isImmune() {
        return isImmune;
    }
}