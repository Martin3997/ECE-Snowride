# SnowRide – code (Java 11 ou plus, aucune bibliothèque externe)

## Compiler, lancer, tester
    javac -d out $(find src -name "*.java")
    java -cp out snowride.app.Main donnees          # application console
    java -cp out snowride.test.Tests donnees        # 180 vérifications automatiques

Lancer depuis le dossier qui contient `donnees/` et `parametres.properties`.

## Organisation (architecture du livrable 3)
- `modele/domaine` : Point, Liaison (abstraite) → Piste / Remontee, Service, DomaineSkiable, énumérations
- `modele/recherche`, `modele/resultat` : préférences, paramètres du parcours, itinéraires, rapports
- `modele/charge` : demandes, Situation (simulation sans toucher au domaine), indicateurs, stratégies (patron Strategy)
- `algo` : Dijkstra (tas binaire), Bfs, Accessibilite (impact, liaisons critiques, composantes), RechercheParcours (DFS),
  AffectationCharge, EdmondsKarp
- `donnees` : ChargeurFichiersTexte (lecture + erreurs avec fichier et ligne), ValidateurDomaine (V6, V8, V9, V11), Parametres
- `service` : façades ; `vue` / `controleur` : MVC en mode console ; `test` : vérifications automatiques
- `donnees/` : jeux D1 à D6 (produits par `outils/GenerateurDonneesReferences.java`)

## Ce que fait le programme
Skieur : lister, itinéraire (durée, longueur, dénivelé ou nombre de remontées, avec niveau maximal et sans téléski),
service le plus proche, parcours de glisse (DFS : durée max, descentes min, boucle ou non, budget de nœuds).
Gestionnaire : fermer / rouvrir, simuler une fermeture, liaisons critiques, composantes connexes, saturation des remontées
(charge, taux, attente, flux maximum, coupe minimale), simulation de stratégies (+20 %, remplacer, doubler),
sauvegarde de l'état dans `etat.txt`.
Chargement : une erreur bloquante = domaine refusé en entier (H43) ; toutes les erreurs sont listées ;
les avertissements n'empêchent pas le chargement (menu « Rapport de chargement »).

## Limites connues (à écrire dans le rapport)
- Un seul critère est minimisé à la fois ; le « multicritère » = critère + filtres (niveau max, types de remontées).
- Affectation de charge « tout ou rien » : les skieurs ne contournent pas les files (H38).
- `ServiceCapacite` suppose une seule origine par scénario pour le flux maximum (H37).
- Pas d'interface graphique, pas de tests JUnit (les tests sont dans `snowride.test.Tests`, faciles à convertir).
- Domaine D6 : 34 avertissements « point pendant » (normal pour un domaine généré au hasard).
