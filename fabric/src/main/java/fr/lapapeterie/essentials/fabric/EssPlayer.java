package fr.lapapeterie.essentials.fabric;

/**
 * Méthodes de ServerPlayer ajoutées par Forge et utilisées par le code commun.
 * Injectée dans ServerPlayer (fabric.mod.json, loom:injected_interfaces), implémentée par ServerPlayerMixin.
 */
public interface EssPlayer {
    /** Fabric recalcule le nom affiché à chaque appel : rien à faire. */
    default void refreshDisplayName() {}

    /** Renvoie le nom de la liste Tab aux joueurs. */
    default void refreshTabListName() {}
}
