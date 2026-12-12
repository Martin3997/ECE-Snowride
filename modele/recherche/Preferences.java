package snowride.modele.recherche;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import snowride.modele.domaine.*;

/** Préférences d'un skieur : critère à minimiser, niveau maximal, niveaux et types de remontées refusés. */
public class Preferences {
    private final Critere critere;
    private final Set<Niveau> niveauxRefuses = EnumSet.noneOf(Niveau.class);
    private final Set<TypeRemontee> typesRefuses = EnumSet.noneOf(TypeRemontee.class);

    public Preferences(Critere critere) { this.critere = critere; }

    public Preferences refuser(Niveau n) { niveauxRefuses.add(n); return this; }
    /** Refuse tous les niveaux plus difficiles que n (VERTE < BLEUE < ROUGE < NOIRE). */
    public Preferences niveauMax(Niveau n) {
        for (Niveau x : Niveau.values()) if (x.ordinal() > n.ordinal()) niveauxRefuses.add(x);
        return this;
    }
    public Preferences refuserType(TypeRemontee t) { typesRefuses.add(t); return this; }

    public Critere getCritere() { return critere; }
    public Set<Niveau> getNiveauxRefuses() { return niveauxRefuses; }
    public Set<TypeRemontee> getTypesRefuses() { return typesRefuses; }

    /** Filtre utilisé par les algorithmes : liaison ouverte et acceptée. */
    public Predicate<Liaison> filtre() { return filtre(l -> true); }

    /** Idem, avec une condition supplémentaire (ex. liaisons simulées fermées). */
    public Predicate<Liaison> filtre(Predicate<Liaison> en_plus) {
        return l -> l.estOuverte() && en_plus.test(l)
                && !(l instanceof Piste && niveauxRefuses.contains(((Piste) l).getNiveau()))
                && !(l instanceof Remontee && typesRefuses.contains(((Remontee) l).getType()));
    }
}
