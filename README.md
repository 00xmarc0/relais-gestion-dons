# Relais — Gestion des associations et des dons

Projet d’architecture logicielle, ENSA Agadir. Les cinq applications Spring Boot communiquent par REST/JSON. Les données restent dans trois bases H2 sur disque.

## Démarrage sous Windows avec Docker Desktop
Activer les conteneurs Linux dans Docker Desktop. Extraire entièrement le ZIP. Dans PowerShell, se placer dans le dossier qui contient `compose.yaml` et exécuter :

```powershell
Copy-Item .env.example .env
notepad .env
```

Choisir le mot de passe initial de l’administrateur (10 caractères minimum, 72 octets maximum). Enregistrer le fichier, puis lancer :

```powershell
docker compose up --build -d
docker compose logs -f passerelle
```

Ouvrir http://localhost:8080 et se connecter avec ADMIN_EMAIL et ADMIN_PASSWORD. L’adresse proposée est admin@association.test. Au premier lancement, le téléchargement des images et des dépendances nécessite Internet. Les services peuvent prendre quelques dizaines de secondes pour apparaître dans Eureka. Le mot de passe du fichier initialise uniquement une base de comptes vide. Dans l’interface, la page Utilisateurs permet ensuite de modifier le compte.

Pour arrêter les conteneurs et conserver les données : `docker compose down`. Pour relancer : `docker compose up -d`. Chaque base possède un volume nommé.

## Démonstration
Depuis l’interface, créer une association et un donateur, créer une campagne pour cette association, puis enregistrer un don daté pendant la campagne. Ouvrir Rapports et choisir une période. Le bouton « Imprimer / PDF » permet d’enregistrer le bilan depuis le navigateur.

Pour reproduire les données des captures, sur une base métier vide et avec Python 3 installé :

```powershell
py scripts/demo.py
```

Le script demande le mot de passe et utilise l’adresse administrateur proposée. En cas d’adresse personnalisée, définir $env:ADMIN_EMAIL avant le lancement. Le script utilise les API de la passerelle. Sa connexion renouvelle la session du compte.

## Alternative sans Docker
Installer un JDK 17 ou 21 et Maven 3.9. Depuis la racine, le script PowerShell `./scripts/lancer-local.ps1` compile et démarre les cinq services. Garder la fenêtre ouverte.

Pour les démarrer manuellement, compiler depuis la racine avec `mvn clean package`. Ouvrir cinq fenêtres PowerShell à cette même racine. Dans **chaque fenêtre**, affecter `$env:EUREKA_INSTANCE_IP_ADDRESS="127.0.0.1"`, puis lancer une application par fenêtre. Pour un lancement local, lier chaque service à la boucle locale comme ci-dessous.

```powershell
# Fenêtre 1
java -jar annuaire/target/annuaire-1.0.0.jar --server.address=127.0.0.1
# Fenêtre 2
$env:ADMIN_PASSWORD="VOTRE_MOT_DE_PASSE"
java -jar identite/target/identite-1.0.0.jar --server.address=127.0.0.1
# Fenêtre 3
java -jar repertoire/target/repertoire-1.0.0.jar --server.address=127.0.0.1
# Fenêtre 4
java -jar collecte/target/collecte-1.0.0.jar --server.address=127.0.0.1
# Fenêtre 5
java -jar passerelle/target/passerelle-1.0.0.jar --server.address=127.0.0.1
```

Accès local à l’annuaire : http://localhost:8761. Lors d’un lancement direct, le dossier data contient les bases. Arrêt : Ctrl+C dans chaque fenêtre.

## Collection Postman
Importer `postman/Relais.postman_collection.json`. Dans Variables, renseigner `password` avec le mot de passe courant, et `email` si nécessaire. Vérifier `baseUrl`, par défaut http://localhost:8080. Lancer **Run collection** dans l’ordre sur une base de test. Le scénario mémorise les identifiants créés et le jeton. Il crée ses propres données, supprime le don et le compte de test et archive les trois fiches de référence. La connexion de test remplace toute session précédente du même compte.

## Dossiers
- annuaire, passerelle : découverte et point d’entrée web.
- identite, repertoire, collecte : sources Java et configuration de chaque microservice.
- docs : rapport Word, architecture, contrats REST, diagrammes et captures.
- postman : scénario de test exécutable ; scripts : données de démonstration.
