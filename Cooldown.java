package ch.epfl.cs107.icmaze.actor.util;

/**
 * Classe utilitaire pour gérer les temps d'attente (cooldowns).
 *
 * Un Cooldown est un compteur de temps qui peut être utilisé pour:
 * - Limiter la fréquence d'une action (ex: attaques, transitions d'état)
 * - Créer des périodes d'immunité
 * - Temporiser des événements
 *
 * Le cooldown accumule le temps passé et signale quand la durée est atteinte.
 */
public final class Cooldown {

    // ===== ATTRIBUTS =====

    /** Temps écoulé depuis le dernier reset */
    private float elapsedTime;

    /** Durée du cooldown (temps à attendre) */
    private float cooldownDuration;

    // ===== CONSTRUCTEUR =====

    /**
     * Crée un nouveau Cooldown avec la durée spécifiée.
     *
     * @param cooldownDuration La durée du cooldown en secondes
     */
    public Cooldown(float cooldownDuration) {
        this.cooldownDuration = cooldownDuration;
        this.elapsedTime = 0f;
    }

    // ===== MÉTHODES PRINCIPALES =====

    /**
     * Met à jour le cooldown et vérifie s'il est terminé.
     * Si le cooldown est prêt, il est automatiquement réinitialisé.
     *
     * @param deltaTime Le temps écoulé depuis la dernière frame
     * @return true si le cooldown est terminé (prêt à être utilisé)
     */
    public boolean ready(float deltaTime) {
        elapsedTime += deltaTime;
        if (elapsedTime >= cooldownDuration) {
            elapsedTime = 0f;
            return true;
        }
        return false;
    }

    /**
     * Vérifie si le cooldown est prêt sans le mettre à jour.
     * Utile pour vérifier l'état sans consommer le cooldown.
     *
     * @return true si le temps écoulé dépasse la durée
     */
    public boolean isReady() {
        return elapsedTime >= cooldownDuration;
    }

    /**
     * Réinitialise le cooldown à zéro.
     * Utilisé pour redémarrer le compteur après une action.
     */
    public void reset() {
        elapsedTime = 0f;
    }

    /**
     * Force le cooldown à être immédiatement prêt.
     * Utile pour des situations spéciales où on veut ignorer le cooldown.
     */
    public void forceReady() {
        elapsedTime = cooldownDuration;
    }

    // ===== GETTERS / SETTERS =====

    /**
     * Retourne le temps écoulé depuis le dernier reset.
     *
     * @return Le temps écoulé en secondes
     */
    public float getElapsedTime() {
        return elapsedTime;
    }

    /**
     * Retourne la durée totale du cooldown.
     *
     * @return La durée du cooldown en secondes
     */
    public float getCooldownDuration() {
        return cooldownDuration;
    }

    /**
     * Modifie la durée du cooldown.
     * Ne réinitialise pas le temps écoulé.
     *
     * @param newDuration La nouvelle durée en secondes
     */
    public void setCooldownDuration(float newDuration) {
        this.cooldownDuration = newDuration;
    }

    /**
     * Retourne la progression du cooldown (0.0 à 1.0).
     *
     * @return Le pourcentage de temps écoulé
     */
    public float getProgress() {
        if (cooldownDuration <= 0) {
            return 1f;
        }
        return Math.min(1f, elapsedTime / cooldownDuration);
    }

    /**
     * Retourne le temps restant avant que le cooldown soit prêt.
     *
     * @return Le temps restant en secondes (0 si prêt)
     */
    public float getRemainingTime() {
        return Math.max(0f, cooldownDuration - elapsedTime);
    }

    /**
     * Retourne le compteur d'immunité pour l'effet de clignotement.
     * Utilisé principalement pour l'affichage.
     *
     * @return Le temps écoulé converti en entier
     */
    public int getBlinkCounter() {
        return (int) (elapsedTime * 60);  // Approximation basée sur 60 FPS
    }
}