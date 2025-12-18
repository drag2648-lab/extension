package ch.epfl.cs107.icmaze.actor.enemies;

import ch.epfl.cs107.icmaze.Difficulty;
import ch.epfl.cs107.icmaze.RandomGenerator;
import ch.epfl.cs107.icmaze.actor.ICMazePlayer;
import ch.epfl.cs107.icmaze.actor.util.Cooldown;
import ch.epfl.cs107.icmaze.handler.ICMazeInteractionVisitor;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;
import ch.epfl.cs107.play.engine.actor.OrientedAnimation;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;
import ch.epfl.cs107.play.math.Vector;
import ch.epfl.cs107.play.window.Canvas;

/**
 * Le monstre tronc (LogMonster) est un ennemi capable de naviguer dans les labyrinthes.
 */
public class LogMonster extends PathFinderEnemy {

    public enum State {
        SLEEPING,
        RANDOM_WALKING,
        TARGET_WALKING
    }

    private static final int MAX_HEALTH_POINTS = 3;
    private static final int ANIMATION_DURATION = 12;
    private static final int ATTACK_DAMAGE = 1;
    private static final int PERCEPTION_RADIUS = 5;
    private static final float REORIENTATION_COOLDOWN = 0.75f;
    private static final float TRANSITION_COOLDOWN = 3.0f;
    private static final float ATTACK_COOLDOWN = 1.5f;

    private State state;
    private int difficulty;
    private Cooldown reorientationCooldown;
    private Cooldown transitionCooldown;
    private Cooldown attackCooldown;
    private OrientedAnimation targetAnimation;
    private OrientedAnimation randomAnimation;
    private OrientedAnimation sleepingAnimation;
    private final LogMonsterInteractionHandler handler;

    public LogMonster(Area area, Orientation orientation, DiscreteCoordinates position,
                      State initialState, int difficulty) {
        super(area, orientation, position, PERCEPTION_RADIUS);

        this.state = initialState;
        this.difficulty = difficulty;
        this.handler = new LogMonsterInteractionHandler();

        this.reorientationCooldown = new Cooldown(REORIENTATION_COOLDOWN);
        this.transitionCooldown = new Cooldown(TRANSITION_COOLDOWN);
        this.attackCooldown = new Cooldown(ATTACK_COOLDOWN);

        createAnimations();
    }

    private void createAnimations() {
        Vector anchor = new Vector(-0.5f, -0.5f);

        Orientation[] targetOrders = {
                Orientation.DOWN, Orientation.UP,
                Orientation.RIGHT, Orientation.LEFT
        };
        targetAnimation = new OrientedAnimation(
                "icmaze/logMonster",
                ANIMATION_DURATION / 3,
                this,
                anchor,
                targetOrders,
                4, 2, 2, 32, 32,
                true
        );

        Orientation[] randomOrders = {
                Orientation.DOWN, Orientation.UP,
                Orientation.RIGHT, Orientation.LEFT
        };
        randomAnimation = new OrientedAnimation(
                "icmaze/logMonster_random",
                ANIMATION_DURATION / 3,
                this,
                anchor,
                randomOrders,
                4, 2, 2, 32, 32,
                true
        );

        Orientation[] sleepOrders = {
                Orientation.DOWN, Orientation.LEFT,
                Orientation.UP, Orientation.RIGHT
        };
        sleepingAnimation = new OrientedAnimation(
                "icmaze/logMonster.sleeping",
                ANIMATION_DURATION / 3,
                this,
                anchor,
                sleepOrders,
                4, 2, 2, 32, 32,
                true
        );
    }

    @Override
    public int getMaxHealthPoints() {
        return MAX_HEALTH_POINTS;
    }

    @Override
    protected Orientation getNextOrientation() {
        switch (state) {
            case SLEEPING:
                return getOrientation().hisLeft();
            case RANDOM_WALKING:
                Orientation[] orientations = Orientation.values();
                return orientations[RandomGenerator.rng.nextInt(orientations.length)];
            case TARGET_WALKING:
                return getOrientationTowardsTarget();
            default:
                return null;
        }
    }

    @Override
    public void update(float deltaTime) {
        super.update(deltaTime);

        if (isDead() || isDying()) {
            return;
        }

        getCurrentAnimation().update(deltaTime);

        switch (state) {
            case SLEEPING:
                updateSleeping(deltaTime);
                break;
            case RANDOM_WALKING:
                updateRandomWalking(deltaTime);
                break;
            case TARGET_WALKING:
                updateTargetWalking(deltaTime);
                break;
        }
    }

    private void updateSleeping(float deltaTime) {
        if (reorientationCooldown.ready(deltaTime)) {
            orientate(getOrientation().hisLeft());
        }

        if (transitionCooldown.ready(deltaTime)) {
            double pTransition = calculateTransitionProbability();
            if (RandomGenerator.rng.nextDouble() < pTransition) {
                state = State.RANDOM_WALKING;
            }
        }
    }

    private void updateRandomWalking(float deltaTime) {
        if (reorientationCooldown.ready(deltaTime)) {
            Orientation newOrientation = getNextOrientation();
            orientateAndMove(newOrientation, MOVE_DURATION);
        }

        if (transitionCooldown.ready(deltaTime) && hasTarget()) {
            double pTransition = calculateTransitionProbability();
            if (RandomGenerator.rng.nextDouble() < pTransition) {
                state = State.TARGET_WALKING;
            }
        }
    }

    private void updateTargetWalking(float deltaTime) {
        if (!hasTarget()) {
            state = State.RANDOM_WALKING;
            return;
        }

        // Attaquer si le joueur est en face
        if (isTargetInFront() && attackCooldown.ready(deltaTime)) {
            getTarget().takeDamage(ATTACK_DAMAGE);
            attackCooldown.reset();
        }

        // Se déplacer vers la cible
        if (reorientationCooldown.ready(deltaTime)) {
            Orientation newOrientation = getOrientationTowardsTarget();
            if (newOrientation != null) {
                orientateAndMove(newOrientation, MOVE_DURATION);
            }
        }

        if (transitionCooldown.ready(deltaTime)) {
            double pTransition = calculateTransitionProbability();
            double pSleep = 1.0 - pTransition;
            if (RandomGenerator.rng.nextDouble() < pSleep) {
                state = State.SLEEPING;
                clearTarget();
            }
        }
    }

    private double calculateTransitionProbability() {
        return (double) Difficulty.HARDEST / difficulty;
    }

    @Override
    protected void drawEnemy(Canvas canvas) {
        getCurrentAnimation().draw(canvas);
    }

    private OrientedAnimation getCurrentAnimation() {
        switch (state) {
            case SLEEPING:
                return sleepingAnimation;
            case RANDOM_WALKING:
                return randomAnimation;
            case TARGET_WALKING:
                return targetAnimation;
            default:
                return null;
        }
    }

    @Override
    public void interactWith(Interactable other, boolean isCellInteraction) {
        other.acceptInteraction(handler, isCellInteraction);
    }

    public boolean canInteract() {
        return state != State.SLEEPING;
    }

    @Override
    public boolean wantsCellInteraction() {
        return canInteract() && !isDying();
    }

    @Override
    public boolean wantsViewInteraction() {
        return true;
    }

    public State getState() {
        return state;
    }

    public void forceSleep() {
        state = State.SLEEPING;
        clearTarget();
    }

    private class LogMonsterInteractionHandler implements ICMazeInteractionVisitor {
        @Override
        public void interactWith(ICMazePlayer player, boolean isCellInteraction) {
            if (!isCellInteraction) {
                for (DiscreteCoordinates cell : getFieldOfViewCells()) {
                    if (player.getCurrentMainCellCoordinates().equals(cell)) {
                        state = State.TARGET_WALKING;
                        setTarget(player);
                    }
                }
            }

            if (isCellInteraction && canInteract()) {
                player.takeDamage(ATTACK_DAMAGE);
            }
        }
    }
}