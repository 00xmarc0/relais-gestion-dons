# API REST
Point d’entrée local : http://localhost:8080/api. Corps et réponses JSON, sauf réponse 204 vide. Fournir Content-Type: application/json et Authorization: Bearer <token> sur les routes protégées. Les identifiants sont des entiers générés ; les dates suivent AAAA-MM-JJ. Tous les montants sont en MAD.

## Sessions
| Méthode et route relative | Entrée | Réponse |
|---|---|---|
| POST /auth/login | email, password | 200, objet token et user (id, nom, email, role) |
| GET /auth/me | Jeton | 200, utilisateur courant |
| POST /auth/logout | Jeton | 204, jeton révoqué |

## Ressources
Pour chaque ressource R du tableau suivant, les cinq routes sont disponibles.

| Méthode et route | Corps | Résultat |
|---|---|---|
| GET /R | Aucun | 200, tableau, y compris les fiches archivées |
| GET /R/{id} | Aucun | 200, objet |
| POST /R | Champs de création | 201, objet créé avec id |
| PUT /R/{id} | Champs complets | 200, objet modifié |
| DELETE /R/{id} | Aucun | 204, retrait selon la règle ci-dessous |

| R | Champs de création et de modification | Effet du retrait |
|---|---|---|
| utilisateurs | nom, email unique, role ADMIN ou GESTIONNAIRE, password | Suppression ; opération réservée aux administrateurs, suppression de soi refusée |
| associations | nom, ville, objet | Archivage ; archiver d’abord les campagnes rattachées |
| donateurs | nom, email valide | Archivage ; historique conservé |
| campagnes | nom, associationId, objectif, debut, fin | Archivage ; les dons passés restent consultables |
| dons | donateurId, campagneId, montant, dateDon | Suppression ; le bilan est recalculé |

Les objets du répertoire renvoient aussi le booléen archive. Une fiche archivée est figée. PUT /utilisateurs accepte un password vide pour conserver le précédent. La réponse d’un compte ne contient jamais le mot de passe. Un utilisateur qui modifie son propre compte doit se reconnecter. L’association et les dates d’une campagne sont fixées à la création. La fin doit être postérieure ou égale au début. Les montants et les objectifs doivent être strictement positifs avec deux décimales maximum. Un don ne peut pas être futur et doit se situer entre les dates de la campagne inclues.

## Exemple de création de don
```http
POST /api/dons
Content-Type: application/json
Authorization: Bearer <token>
```
```json
{"donateurId":1,"campagneId":1,"montant":250.50,"dateDon":"2026-12-10"}
```
Les deux identifiants doivent exister et être actifs à cette date de saisie ; la date du don doit être comprise dans la campagne.

## Rapports
GET /rapports?debut=2026-12-01&fin=2026-12-31. Les deux paramètres sont facultatifs. Réponse 200. Exemple pour un seul don :
```json
{"total":250.50,"nombre":1,"parCampagne":{"1":250.50},"parDonateur":{"1":250.50}}
```

## Erreurs
| HTTP | Cas |
|---|---|
| 400 | Montant nul, date future, champ requis absent, période inversée |
| 401 | Identifiants incorrects ou jeton invalide |
| 403 | Gestion des comptes demandée par un gestionnaire |
| 404 | Fiche demandée inexistante |
| 409 | Fiche archivée, conflit de dates, adresse de compte déjà utilisée |
| 422 | Identifiant de donateur ou de campagne inconnu lors de la saisie du don |
| 503 | Répertoire indisponible lors de la vérification d’un don |
