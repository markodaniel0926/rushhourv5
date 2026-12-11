package rush.hour.service;

import rush.hour.model.Board;

/**
 * Jatekos-strategia (emberi iranyitas vagy AI ellenfel).
 */
public interface PlayerStrategy {

    /**
     * Vegrehajt egy lepest a megadott jatekallapoton.
     *
     * @param board aktualis tabla
     * @param gameManager jatekmenedzser
     * @return lepesleiras vagy null, ha nem tortent lepes
     */
    String executeTurn(Board board, GameManager gameManager);
}