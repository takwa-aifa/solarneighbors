# Plan de travail – SolarNeighbors (jusqu'à vendredi)

## 0. Aujourd'hui (lundi) – mise en route (1 h)

1. **Une seule personne** (Takwa) crée le dépôt GitHub `solarneighbors` (public, **sans** README) et ajoute Nesrin comme collaboratrice
   (Settings → Collaborators).
2. Dézipper le projet, puis :

```bash
cd solarneighbors
git init -b main
git add pom.xml .gitignore .dockerignore README.md docs/ docker/ docker-compose.yml scripts/
git commit -m "chore: project skeleton, docker-compose, docs"
git remote add origin https://github.com/takwa-aifa/solarneighbors.git
git push -u origin main
git checkout -b develop && git push -u origin develop
```

3. Chacune pousse **ses modules sur sa branche** après les avoir lus et testés (voir répartition), puis ouvre une
   *Pull Request* vers `develop`, que l'autre relit et fusionne. C'est ce suivi (branches + PR + commits) que le prof verra.

```bash
git checkout develop && git pull
git checkout -b feature/grid-operator-soap
git add grid-contract grid-operator-service
git commit -m "feat(grid): SOAP Grid Operator (WSDL, CheckConnection, DeclareInjection, SOAP Fault, H2)"
git push -u origin feature/grid-operator-soap
# -> GitHub : "Compare & pull request" vers develop
```

4. Vendredi matin : PR `develop` → `main` + tag `v1.0`.

## 1. Répartition (chacune maîtrise et présente sa partie)

| Takwa – REST + SOAP | Nesrin – gRPC + orchestration |
|---|---|
| `feature/grid-operator-soap` : grid-contract, grid-operator-service | `feature/grpc-contracts` : grpc-contract (.proto) |
| `feature/producers-rest` : producers-service | `feature/meters-grpc` : meters-service + meter-simulator |
| `feature/certificates-rest` : certificates-service | `feature/price-grpc` : price-service |
| `feature/gateway` : api-gateway + dashboard | `feature/exchanges-orchestration` : exchanges-service (Resilience4j) |
| `feature/docker` : Dockerfiles + docker-compose | `feature/demo-scripts` : scripts/ |

Ordre de fusion conseillé (dépendances) : grpc-contracts → grid-operator-soap → meters → price → producers →
certificates → exchanges → gateway → docker → demo-scripts.

## 2. Planning

| Jour | Objectif |
|---|---|
| **Lun** | Dépôt GitHub, `docker compose up --build` qui démarre, dashboard ouvert sur http://localhost:8080 |
| **Mar** | Chacune lit son code, teste ses endpoints (Swagger, `scripts/demo.http`), pousse ses branches + PR |
| **Mer** | Tests de bout en bout + scénarios de résilience (README § Resilience demo), corrections |
| **Jeu** | Présentation .pptx (je la prépare dès que vous confirmez que tout marche) + 2 répétitions chronométrées |
| **Ven** | Démo live. Plan B : vidéo de la démo enregistrée jeudi (OBS / Xbox Game Bar `Win+Alt+R`) |

## 3. Checklist « ça marche »

- [ ] `docker compose ps` : tous les services `healthy` (le simulateur n'a pas de healthcheck)
- [ ] Dashboard : le prix bouge toutes les 5 s (cycle jour/nuit simulé de 3 min)
- [ ] Inscription producteur `GC-1001` OK ; `GC-2001` refusé (suspendu) ; `GC-9999` refusé (SOAP Fault)
- [ ] Publier une offre, l'acheter → statut `CERTIFIED`, facture, certificat vérifiable
- [ ] Achat sans clé API → 401 ; achat > quantité restante → 409
- [ ] `docker compose stop price-service` → achat avec `FALLBACK_LAST_KNOWN`
- [ ] `docker compose stop grid-operator-service` → 3 tentatives dans les logs, échange `FAILED`, offre libérée
- [ ] Redémarrage complet (`docker compose down` puis `up`) → les données sont toujours là (volumes)

## 4. Questions probables du prof (à préparer)

- **Pourquoi gRPC pour Meters/Price ?** Flux continu de petits messages (client streaming), diffusion live (server
  streaming), Protobuf binaire + HTTP/2 = faible latence, contrat typé `.proto`.
- **Pourquoi SOAP pour Grid Operator ?** Système institutionnel simulé : contrat strict XSD/WSDL, validation du
  schéma, erreurs standardisées (SOAP Fault), interopérabilité avec des SI anciens.
- **Pourquoi REST pour le reste ?** Exposé aux clients web/mobile, ressources CRUD, documenté par OpenAPI, cacheable,
  vérification d'un certificat par simple lien HTTP.
- **Que se passe-t-il si Price tombe ?** Timeout 2 s (deadline gRPC) → circuit breaker ouvert après 50 % d'échecs sur
  5 appels → fallback = dernier prix connu ; le champ `priceSource` le montre.
- **Et si le Grid Operator tombe ?** Retry ×3 avec backoff exponentiel (500 ms, 1 s) uniquement sur erreurs réseau ;
  pas de retry sur SOAP Fault (erreur métier). Le serveur est idempotent par `exchangeReference`. Échec final →
  compensation (libération de la réservation) = mini-saga.
- **Une base par service ?** Oui (database-per-service) : 5 bases dans une même instance PostgreSQL + H2 fichier pour
  le Grid Operator. Aucun service n'accède à la base d'un autre.
- **Deux achats simultanés sur la même offre ?** Verrouillage optimiste (`@Version`) dans Producers → 409.
- **Authentification ?** Filtre global de la gateway : clé `X-API-KEY` obligatoire sauf consultation publique
  (offres, prix, certificats).
