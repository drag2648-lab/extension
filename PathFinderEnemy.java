package ch.epfl.cs107.icmaze.actor.enemies;

import ch.epfl.cs107.icmaze.actor.ICMazePlayer;
import ch.epfl.cs107.icmaze.area.ICMazeArea;
import ch.epfl.cs107.play.areagame.AreaGraph;
import ch.epfl.cs107.play.areagame.actor.Interactable;
import ch.epfl.cs107.play.areagame.actor.Interactor;
import ch.epfl.cs107.play.areagame.area.Area;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.math.Orientation;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public abstract class PathFinderEnemy extends Enemy implements Interactor {

    protected static final int MOVE_DURATION = 10;
    private ICMazePlayer target;
    private final int perceptionRadius;

    public PathFinderEnemy(Area area, Orientation orientation,
                           DiscreteCoordinates position, int perceptionRadius) {
        super(area, orientation, position);
        this.perceptionRadius = perceptionRadius;
        this.target = null;
    }

    protected abstract Orientation getNextOrientation();

    protected Orientation getOrientationTowardsTarget() {
        if (target == null) {
            return null;
        }

        AreaGraph graph = getAreaGraph();
        if (graph == null) {
            return null;
        }

        DiscreteCoordinates currentPos = getCurrentMainCellCoordinates();
        DiscreteCoordinates targetPos = target.getCurrentMainCellCoordinates();

        Queue<Orientation> path = graph.shortestPath(currentPos, targetPos);

        if (path != null && !path.isEmpty()) {
            return path.poll();
        }

        return null;
    }

    private AreaGraph getAreaGraph() {
        Area area = getOwnerArea();
        if (area instanceof ICMazeArea) {
            return ((ICMazeArea) area).getAreaGraph();
        }
        return null;
    }

    protected boolean moveOneStep(int duration) {
        if (!isDisplacementOccurs()) {
            return move(duration);
        }
        return false;
    }

    protected boolean orientateAndMove(Orientation newOrientation, int duration) {
        if (newOrientation != null && !isDisplacementOccurs()) {
            orientate(newOrientation);
            return move(duration);
        }
        return false;
    }

    @Override
    public List<DiscreteCoordinates> getFieldOfViewCells() {
        List<DiscreteCoordinates> fieldOfView = new ArrayList<>();
        DiscreteCoordinates center = getCurrentMainCellCoordinates();

        for (int dx = -perceptionRadius; dx <= perceptionRadius; dx++) {
            for (int dy = -perceptionRadius; dy <= perceptionRadius; dy++) {
                int x = center.x + dx;
                int y = center.y + dy;

                if (x >= 0 && y >= 0) {
                    fieldOfView.add(new DiscreteCoordinates(x, y));
                }
            }
        }

        return fieldOfView;
    }

    @Override
    public boolean wantsViewInteraction() {
        return true;
    }

    @Override
    public boolean wantsCellInteraction() {
        return hasTarget() && !isDying() && !isDead();
    }

    public void setTarget(ICMazePlayer player) {
        this.target = player;
    }

    public ICMazePlayer getTarget() {
        return target;
    }

    public boolean hasTarget() {
        return target != null;
    }

    public void clearTarget() {
        this.target = null;
    }

    public boolean isTargetInRange() {
        if (target == null) {
            return false;
        }

        DiscreteCoordinates myPos = getCurrentMainCellCoordinates();
        DiscreteCoordinates targetPos = target.getCurrentMainCellCoordinates();

        int dx = Math.abs(targetPos.x - myPos.x);
        int dy = Math.abs(targetPos.y - myPos.y);

        return dx <= perceptionRadius && dy <= perceptionRadius;
    }

    public boolean isTargetInFront() {
        if (target == null) {
            return false;
        }

        DiscreteCoordinates frontCell = getCurrentMainCellCoordinates()
                .jump(getOrientation().toVector());
        DiscreteCoordinates targetPos = target.getCurrentMainCellCoordinates();

        return frontCell.equals(targetPos);
    }

    public int getPerceptionRadius() {
        return perceptionRadius;
    }
}