package ch.epfl.cs107.icmaze.actor;

import ch.epfl.cs107.icmaze.actor.collectable.Heart;
import ch.epfl.cs107.icmaze.actor.collectable.Key;
import ch.epfl.cs107.icmaze.actor.collectable.Pickaxe;
import ch.epfl.cs107.icmaze.actor.enemies.Boss;
import ch.epfl.cs107.icmaze.actor.enemies.Enemy;
import ch.epfl.cs107.icmaze.actor.enemies.LogMonster;
import ch.epfl.cs107.icmaze.actor.projectiles.WaterProjectile;
import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.actor.Interactor;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.OrientedAnimation;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.math.Vector;
import ch.epfl.cs107.play.window.Button;
import ch.epfl.cs107.play.window.Canvas;
import ch.epfl.cs107.play.window.Keyboard;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static ch.epfl.cs107.icmaze.KeyBindings.PLAYER_KEY_BINDINGS;

public class ICMazePlayer extends ICMazeActor implements Interactor {

    public enum State {
        IDLE,
        INTERACTING,
        ATTACKING_WITH_PICKAXE,
        DYING,
        DEAD
    }

    private State state;

    // Constantes
    private static final int MOVE_DURATION = 8;
    private static final int ANIMATION_DURATION = 4;
    private static final int PICKAXE_ANIMATION_DURATION = 12;
    private static final String SPRITE_PREFIX = "icmaze/player";
    private static final int MAX_HEALTH = 10;

    // Animations
    private final OrientedAnimation baseAnimation;
    private final OrientedAnimation pickaxeAnimation;
    private final ICMazePlayerInteractionHandler handler;

    // Santé
    private int healthPoints;
    private Health healthBar;

    // Inventaire
    private final Set<Integer> collectedKeys = new HashSet<>();
    private boolean hasPickaxe = false;

    // Portail à traverser
    private Portal portalToEnter = null;

    // Flag pour indiquer que le joueur doit être réinitialisé
    private boolean needsReset = false;

    public ICMazePlayer(Area area, Orientation orientation, DiscreteCoordinates position) {
        super(area, orientation, position);

        state = State.IDLE;
        handler = new ICMazePlayerInteractionHandler();

        // Initialiser la santé
        this.healthPoints = MAX_HEALTH;
        this.healthBar = new Health(
                this,
                ch.epfl.cs107.play.math.Transform.I.translated(0, 1.5f),
                MAX_HEALTH,
                true
        );

        // Animation de base
        Vector anchor = new Vector(0f, 0f);
        Orientation[] orders = {
                Orientation.DOWN,
                Orientation.RIGHT,
                Orientation.UP,
                Orientation.LEFT
        };

        baseAnimation = new OrientedAnimation(
                SPRITE_PREFIX,
                ANIMATION_DURATION,
                this,
                anchor,
                orders,
                4,
                1,
                2,
                16,
                32,
                true
        );

        // CORRECTION: Animation de pioche avec LOOP = false
        Vector pickaxeAnchor = new Vector(-0.5f, 0f);
        Orientation[] pickaxeOrders = {
                Orientation.DOWN,
                Orientation.UP,
                Orientation.RIGHT,
                Orientation.LEFT
        };

        pickaxeAnimation = new OrientedAnimation(
                SPRITE_PREFIX + ".pickaxe",
                PICKAXE_ANIMATION_DURATION,
                this,
                pickaxeAnchor,
                pickaxeOrders,
                4,
                2,
                2,
                32,
                32,
                false  // CORRECTION: false au lieu de true - NE BOUCLE PAS
        );
    }

    @Override
    public boolean takeCellSpace() {
        return state != State.DEAD;
    }

    @Override
    public void update(float deltaTime) {
        Keyboard keyboard = getOwnerArea().getKeyboard();

        switch (state) {
            case IDLE:
                handleMovementInputs();

                // Interaction à distance
                if (!isDisplacementOccurs()
                        && keyboard.get(PLAYER_KEY_BINDINGS.interact()).isPressed()) {
                    state = State.INTERACTING;
                }

                // CORRECTION: Attaque avec pioche - appui unique
                if (!isDisplacementOccurs() && hasPickaxe
                        && keyboard.get(PLAYER_KEY_BINDINGS.pickaxe()).isPressed()) {
                    state = State.ATTACKING_WITH_PICKAXE;
                    pickaxeAnimation.reset();
                }

                // Animation de base
                if (isDisplacementOccurs()) {
                    baseAnimation.update(deltaTime);
                } else {
                    baseAnimation.reset();
                }
                break;

            case INTERACTING:
                if (!keyboard.get(PLAYER_KEY_BINDINGS.interact()).isDown()) {
                    state = State.IDLE;
                }
                break;

            case ATTACKING_WITH_PICKAXE:
                pickaxeAnimation.update(deltaTime);
                if (pickaxeAnimation.isCompleted()) {
                    state = State.IDLE;
                    pickaxeAnimation.reset(); // Réinitialiser pour la prochaine attaque
                }
                break;

            case DYING:
                state = State.DEAD;
                break;

            case DEAD:
                break;
        }

        super.update(deltaTime);

        if (healthPoints <= 0 && state != State.DYING && state != State.DEAD) {
            startDying();
        }
    }

    private void handleMovementInputs() {
        if (state == State.DYING || state == State.DEAD || state == State.ATTACKING_WITH_PICKAXE) {
            return;
        }

        Keyboard keyboard = getOwnerArea().getKeyboard();

        moveIfPressed(Orientation.UP, keyboard.get(PLAYER_KEY_BINDINGS.up()));
        moveIfPressed(Orientation.LEFT, keyboard.get(PLAYER_KEY_BINDINGS.left()));
        moveIfPressed(Orientation.DOWN, keyboard.get(PLAYER_KEY_BINDINGS.down()));
        moveIfPressed(Orientation.RIGHT, keyboard.get(PLAYER_KEY_BINDINGS.right()));
    }

    private void moveIfPressed(Orientation orientation, Button b) {
        if (b != null && b.isDown()) {
            if (!isDisplacementOccurs() && state == State.IDLE) {
                orientate(orientation);
                move(MOVE_DURATION);
            }
        }
    }

    private void startDying() {
        state = State.DYING;
        needsReset = true;
    }

    public boolean needsReset() {
        return needsReset;
    }

    public void resetPlayer() {
        if (needsReset) {
            healthPoints = MAX_HEALTH;
            healthBar.resetHealth();
            collectedKeys.clear();
            hasPickaxe = false;
            portalToEnter = null;
            state = State.IDLE;
            needsReset = false;
            pickaxeAnimation.reset(); // Réinitialiser l'animation
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (state == State.DEAD) {
            return;
        }

        switch (state) {
            case ATTACKING_WITH_PICKAXE:
                pickaxeAnimation.draw(canvas);
                break;
            default:
                baseAnimation.draw(canvas);
                break;
        }

        if (healthPoints > 0) {
            healthBar.draw(canvas);
        }
    }

    public void takeDamage(int damage) {
        if (state == State.DYING || state == State.DEAD) {
            return;
        }

        healthPoints -= damage;
        healthBar.decrease(damage);

        if (healthPoints <= 0) {
            healthPoints = 0;
        }
    }

    public void heal(int amount) {
        if (state == State.DYING || state == State.DEAD) {
            return;
        }

        healthPoints += amount;
        if (healthPoints > MAX_HEALTH) {
            healthPoints = MAX_HEALTH;
        }
        healthBar.increase(amount);
    }

    public int getHealthPoints() {
        return healthPoints;
    }

    public boolean isDead() {
        return healthPoints <= 0 || state == State.DYING || state == State.DEAD;
    }

    public void resetHealth() {
        healthPoints = MAX_HEALTH;
        healthBar.resetHealth();
        state = State.IDLE;
    }

    @Override
    public List<DiscreteCoordinates> getCurrentCells() {
        if (state == State.DEAD) {
            return Collections.emptyList();
        }
        return Collections.singletonList(getCurrentMainCellCoordinates());
    }

    @Override
    public List<DiscreteCoordinates> getFieldOfViewCells() {
        if (state == State.DYING || state == State.DEAD) {
            return Collections.emptyList();
        }
        return Collections.singletonList(
                getCurrentMainCellCoordinates().jump(getOrientation().toVector())
        );
    }

    @Override
    public boolean wantsCellInteraction() {
        return state != State.DYING && state != State.DEAD;
    }

    @Override
    public boolean wantsViewInteraction() {
        return (state == State.INTERACTING || state == State.ATTACKING_WITH_PICKAXE)
                && state != State.DYING && state != State.DEAD;
    }

    @Override
    public void interactWith(Interactable other, boolean isCellInteraction) {
        if (state == State.DYING || state == State.DEAD) {
            return;
        }
        other.acceptInteraction(handler, isCellInteraction);
    }

    @Override
    public void acceptInteraction(AreaInteractionVisitor v, boolean isCellInteraction) {
        ((ICMazeInteractionVisitor) v).interactWith(this, isCellInteraction);
    }

    public boolean hasKey(int keyId) {
        return collectedKeys.contains(keyId);
    }

    public Portal getPortalToEnter() {
        return portalToEnter;
    }

    public void clearPortalToEnter() {
        portalToEnter = null;
    }

    public boolean hasPickaxe() {
        return hasPickaxe;
    }

    public void setHasPickaxe(boolean hasPickaxe) {
        this.hasPickaxe = hasPickaxe;
    }

    public State getState() {
        return state;
    }

    public void setState(State newState) {
        this.state = newState;
    }

    public Set<Integer> getCollectedKeys() {
        return new HashSet<>(collectedKeys);
    }

    public void addKey(int keyId) {
        collectedKeys.add(keyId);
    }

    public void removeKey(int keyId) {
        collectedKeys.remove(keyId);
    }

    public void clearKeys() {
        collectedKeys.clear();
    }

    private class ICMazePlayerInteractionHandler implements ICMazeInteractionVisitor {

        @Override
        public void interactWith(Pickaxe pickaxe, boolean isCellInteraction) {
            if (isCellInteraction && state != State.DYING && state != State.DEAD) {
                pickaxe.collect();
                hasPickaxe = true;
            }
        }

        @Override
        public void interactWith(Heart heart, boolean isCellInteraction) {
            if (isCellInteraction && state != State.DYING && state != State.DEAD) {
                heart.collect();
                heal(2);
            }
        }

        @Override
        public void interactWith(Key key, boolean isCellInteraction) {
            if (isCellInteraction && state != State.DYING && state != State.DEAD) {
                collectedKeys.add(key.getKeyId());
                key.collect();
            }
        }

        @Override
        public void interactWith(Portal portal, boolean isCellInteraction) {
            if (state == State.DYING || state == State.DEAD) {
                return;
            }

            if (!isCellInteraction && state == State.INTERACTING) {
                int keyId = portal.getKeyId();
                if (keyId != Portal.NO_KEY_ID && hasKey(keyId)) {
                    portal.open();
                }
            }

            if (isCellInteraction && portal.isOpen()) {
                portalToEnter = portal;
            }
        }

        @Override
        public void interactWith(Rock rock, boolean isCellInteraction) {
            if (state == State.ATTACKING_WITH_PICKAXE && hasPickaxe) {
                rock.takeDamage(1);
            }
        }

        @Override
        public void interactWith(Enemy enemy, boolean isCellInteraction) {
            if (isCellInteraction && state != State.DYING && state != State.DEAD) {
                takeDamage(1);
            }
        }

        @Override
        public void interactWith(LogMonster monster, boolean isCellInteraction) {
            interactWith((Enemy) monster, isCellInteraction);
        }

        @Override
        public void interactWith(Box box, boolean isCellInteraction) {
            // On ouvre seulement en view interaction (donc pas cell), et seulement quand le joueur "interagit" (touche E)
            if (!isCellInteraction && state == State.INTERACTING) {
                box.tryOpen(ICMazePlayer.this);
            }
        }


        @Override
        public void interactWith(Boss boss, boolean isCellInteraction) {
            if (state == State.DYING || state == State.DEAD) {
                return;
            }

            // Attaque avec la pioche
            if (state == State.ATTACKING_WITH_PICKAXE && hasPickaxe) {
                System.out.println("[Player] Frappe le Boss avec la pioche !");
                boss.onPickaxeHit();  // ✅ CORRECTION: Appelle la bonne méthode
            }

            // Contact avec le Boss
            if (isCellInteraction) {
                System.out.println("[Player] Contact avec Boss - dégâts !");
                takeDamage(1);
            }
        }
        public void interactWith(WaterProjectile projectile, boolean isCellInteraction) {
            if (isCellInteraction && state != State.DYING && state != State.DEAD) {
                System.out.println("[Player] Touché par projectile de feu !");
                takeDamage(1);  // Utilise takeDamage() qui est dans votre ICMazePlayer
                projectile.stop();
            }
        }
    }
}