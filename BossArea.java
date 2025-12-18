package ch.epfl.cs107.icmaze.area.maps;

import ch.epfl.cs107.icmaze.actor.enemies.Boss;
import ch.epfl.cs107.icmaze.actor.Portal;
import ch.epfl.cs107.icmaze.actor.collectable.Key;
import ch.epfl.cs107.icmaze.area.ICMazeArea;
import ch.epfl.cs107.play.math.DiscreteCoordinates;
import ch.epfl.cs107.play.signal.logic.Logic;

/**
 * BossArea avec Boss selon spécifications
 */
public final class BossArea extends ICMazeArea implements Logic {

    // ===== CONSTANTES =====
    private static final int SIZE = 8;
    private static final int BOSS_KEY_ID = -1;

    // ===== ATTRIBUTS =====
    private Boss boss;
    private boolean bossDefeated = false;
    private Key bossKey;

    // ===== CONSTRUCTEUR =====
    public BossArea() {
        super("icmaze/Boss", "SmallArea", SIZE);
    }

    // ===== MÉTHODES OVERRIDE =====
    @Override
    protected void createArea() {
        System.out.println("\n=== CRÉATION BOSS AREA ===");

        // Portail d'entrée verrouillé avec clé ID -1
        addPortal(AreaPortals.W,
                "icmaze/LargeArea[3]",
                getArrivalPosition(AreaPortals.W),
                BOSS_KEY_ID,
                Portal.State.LOCKED);

        System.out.println("✅ Portail créé (verrouillé, clé ID=" + BOSS_KEY_ID + ")");

        // Créer le Boss au milieu de l'aire
        DiscreteCoordinates bossPos = new DiscreteCoordinates(SIZE / 2, SIZE / 2);
        boss = new Boss(this, ch.epfl.cs107.play.math.Orientation.DOWN, bossPos, SIZE);
        registerActor(boss);

        System.out.println("✅ Boss créé à: " + bossPos);
        System.out.println("✅ Taille de l'aire: " + SIZE + "x" + SIZE);
        System.out.println("=== BOSS AREA CRÉÉE ===\n");
    }

    @Override
    public DiscreteCoordinates getPlayerSpawnPosition() {
        // Arrivée par le portail Ouest (depuis LargeArea)
        return getArrivalPosition(AreaPortals.W);
    }

    // ===== MÉTHODES PUBLIQUES =====

    /**
     * Appelé quand le Boss est vaincu
     */
    public void onBossDefeated() {
        if (!bossDefeated) {
            System.out.println("\n=== BOSS VAINCU ===");
            bossDefeated = true;

            // Faire apparaître la clé à la position du Boss
            DiscreteCoordinates keyPos = boss.getCurrentMainCellCoordinates();
            bossKey = new Key(this,
                    ch.epfl.cs107.play.math.Orientation.DOWN,
                    keyPos,
                    BOSS_KEY_ID);
            registerActor(bossKey);

            System.out.println("✅ Clé du Boss apparue à: " + keyPos);
            System.out.println("✅ Portail peut maintenant être ouvert");
            System.out.println("====================\n");
        }
    }

    /**
     * Appelé quand la clé du Boss est collectée
     */
    public void notifyKeyCollected(int keyId) {
        if (keyId == BOSS_KEY_ID && bossDefeated) {
            System.out.println("[BossArea] Clé du Boss collectée !");

            // Ouvrir le portail
            PortalInfo portalInfo = getPortalInfo(AreaPortals.W);
            if (portalInfo != null && portalInfo.portal != null) {
                portalInfo.portal.open();
                System.out.println("[BossArea] Portail ouvert !");
            }
        }
    }

    // ===== LOGIC =====
    @Override
    public boolean isOn() {
        // L'aire est résolue quand le Boss est mort et la clé collectée
        return bossDefeated && (bossKey == null || bossKey.isCollected());
    }

    @Override
    public boolean isOff() {
        return !isOn();
    }

    @Override
    public float getIntensity() {
        return isOn() ? 1.0f : 0.0f;
    }

    // ===== GETTERS =====
    public static int getBossKeyId() {
        return BOSS_KEY_ID;
    }

    public Boss getBoss() {
        return boss;
    }

    public boolean isBossDefeated() {
        return bossDefeated;
    }
}