package ch.epfl.cs107.icmaze.handler;

import ch.epfl.cs107.icmaze.actor.Box;
import ch.epfl.cs107.icmaze.actor.enemies.Boss;
import ch.epfl.cs107.icmaze.actor.enemies.Enemy;
import ch.epfl.cs107.icmaze.actor.ICMazePlayer;
import ch.epfl.cs107.icmaze.actor.enemies.LogMonster;
import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.actor.Rock;
import ch.epfl.cs107.icmaze.actor.collectable.Heart;
import ch.epfl.cs107.icmaze.actor.collectable.Key;
import ch.epfl.cs107.icmaze.actor.collectable.Pickaxe;
import ch.epfl.cs107.icmaze.actor.projectiles.WaterProjectile;
import ch.epfl.cs107.icmaze.actor.projectiles.WaterProjectile;
import ch.epfl.cs107.play.areagame.handler.AreaInteractionVisitor;

/**
 * Interface définissant toutes les méthodes d'interaction possibles dans ICMaze.
 */
public interface ICMazeInteractionVisitor extends AreaInteractionVisitor {

    // ===== INTERACTIONS AVEC LE JOUEUR =====
    default void interactWith(ICMazePlayer player, boolean isCellInteraction) {}

    // ===== INTERACTIONS AVEC LES OBJETS COLLECTABLES =====
    default void interactWith(Pickaxe pickaxe, boolean isCellInteraction) {}
    default void interactWith(Heart heart, boolean isCellInteraction) {}
    default void interactWith(Key key, boolean isCellInteraction) {}

    // ===== INTERACTIONS AVEC LES ÉLÉMENTS DE L'ENVIRONNEMENT =====
    default void interactWith(Portal portal, boolean isCellInteraction) {}
    default void interactWith(Rock rock, boolean isCellInteraction) {}

    // ===== INTERACTIONS AVEC LES ENNEMIS =====
    default void interactWith(Enemy enemy, boolean isCellInteraction) {}
    default void interactWith(LogMonster monster, boolean isCellInteraction) {
        interactWith((Enemy) monster, isCellInteraction);
    }

    default void interactWith(Box box, boolean isCellInteraction) {}


    // ===== ÉTAPE 4: BOSS ET PROJECTILES =====

    /**
     * Interaction avec le Boss final.
     * NOTE: Boss n'hérite PAS de Enemy dans votre implémentation
     * C'est une classe séparée qui étend AreaEntity
     */
    default void interactWith(Boss boss, boolean isCellInteraction) {}

    /**
     * Interaction avec un projectile de feu.
     */
    default void interactWith(WaterProjectile projectile, boolean isCellInteraction) {}
}