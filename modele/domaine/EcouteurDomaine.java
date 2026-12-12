package snowride.modele.domaine;

/** Observateur : prévenu à chaque changement d'état d'une liaison (patron Observateur). */
public interface EcouteurDomaine {
    void etatModifie(Liaison liaison);
}
