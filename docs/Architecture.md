# Architecture de Relais

| Application | Port interne | Responsabilité | Stockage |
|---|---:|---|---|
| passerelle | 8080 | Sert le site, valide la session auprès d’identite et route les requêtes avec Spring Cloud Gateway | Aucun |
| annuaire | 8761 | Registre Eureka, inscription et découverte | Mémoire |
| identite | 8081 | Connexion, profil, révocation et administration des comptes | H2 identite |
| repertoire | 8082 | Associations, donateurs et campagnes, archivage | H2 repertoire |
| collecte | 8083 | Dons et agrégats par campagne et donateur | H2 collecte |

Le navigateur contacte la passerelle. Celle-ci utilise les routes lb:// et Spring Cloud LoadBalancer pour retrouver les instances enregistrées dans Eureka. Le client REST de collecte utilise le même mécanisme pour joindre repertoire. Le serveur Eureka fournit des adresses ; le trafic métier passe ensuite directement entre les applications. En Docker, seul le port de la passerelle est publié sur la boucle locale.

Chaque service métier utilise Spring Data JPA, Hibernate et sa propre base relationnelle H2 persistante. Les campagnes portent un associationId ; les dons portent un donateurId et un campagneId. Les références sont contrôlées par le code métier. Aucun accès direct à la base d’un autre service. Les transactions JPA sont locales ; la lecture du répertoire et l’écriture du don ne forment pas une transaction distribuée. L’archivage maintient les références historiques.

La passerelle demande GET /api/auth/me avant de transmettre une demande métier. Le service identité contrôle aussi le rôle ADMIN pour les comptes. Un administrateur crée les gestionnaires. Les deux rôles gèrent les dossiers associatifs et les dons. Chaque connexion crée un nouveau jeton opaque valide huit heures ; le service conserve son empreinte SHA-256. Les mots de passe sont hachés avec BCrypt. Le navigateur conserve le jeton dans sessionStorage. Une déconnexion, une nouvelle connexion ou une modification du compte révoque la session courante.

Les rapports lisent les dons, appliquent les bornes de dates inclusives et additionnent les montants BigDecimal. Le navigateur retrouve les noms à partir du répertoire puis imprime le bilan. Ce dimensionnement convient à une démonstration locale ; une base de dons volumineuse demanderait pagination et agrégats SQL. Un déploiement public demanderait HTTPS et une authentification des appels internes.
