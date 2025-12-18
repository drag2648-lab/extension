package ch.epfl.cs107.icmaze.actor.projectiles;

import ch.epfl.cs107.icmaze.actor.ICMazePlayer;
import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.Animation;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.window.Canvas;

/**
 * Projectile de feu.
 */
public class WaterProjectile extends Projectile {

    // ===== CONSTANTES =====
    private static final int ANIMATION_DURATION = 12;
    private static final int MAX_DISTANCE = 7;
    private static final int SPEED = 1;
    private static final String SPRITE = "icmaze/waterProjectile";
    private static final int DAMAGE = 1;

    // ===== ATTRIBUTS =====
    private final Animation animation;
    private final WaterProjectileHandler handler = new WaterProjectileHandler();

    // ===== CONSTRUCTEUR =====
    public WaterProjectile(Area area, Orientation orientation, DiscreteCoordinates position) {
        super(area, orientation, position, SPEED, MAX_DISTANCE);

        animation = new Animation(
                SPRITE,
                4, 1, 1,
                this,
                32, 32,
                ANIMATION_DURATION / 4,
                true
        );
    }

    // ===== MÉTHODES OVERRIDE =====
    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);
        animation.update(deltaTime);
    }

    @Override
    protected void drawProjectile(Canvas canvas) {
        animation.draw(canvas);
    }

    @Override
    protected AreaInteractionVisitor getInteractionHandler() {
        return handler;
    }

    // ===== HANDLER D'INTERACTION =====
    private class WaterProjectileHandler implements ICMazeInteractionVisitor {
        @Override
        public void interactWith(ICMazePlayer player, boolean isCellInteraction) {
            if (isCellInteraction) {
                System.out.println("[FireProjectile] Touché le joueur !");
                player.takeDamage(DAMAGE);  // Utilise takeDamage() au lieu de loseLife()
                stop();
            }
        }
    }
}