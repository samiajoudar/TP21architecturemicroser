# Guide de Test - Architecture Microservices Eureka

## Prérequis

1. MySQL Server démarré
2. Java 17+ et Maven installés

## Ordre de lancement

### 1. Démarrer Eureka Server (Port 8761)

```bash
cd eureka-server
mvn spring-boot:run
```

**Vérification** : Ouvrir http://localhost:8761
- Le dashboard Eureka doit s'afficher
- Section "Instances currently registered" doit être vide au début

### 2. Démarrer Service Client (Port 8081)

```bash
cd service-client
mvn spring-boot:run
```

**Vérification** :
- Dashboard Eureka : `SERVICE-CLIENT` doit apparaître dans "Instances currently registered"
- Base de données `clientservicedb` créée automatiquement

### 3. Démarrer Service Car (Port 8082)

```bash
cd service-car
mvn spring-boot:run
```

**Vérification** :
- Dashboard Eureka : `SERVICE-CAR` doit apparaître dans "Instances currently registered"
- Base de données `carservicedb` créée automatiquement
- Les deux services (`SERVICE-CLIENT` et `SERVICE-CAR`) doivent être visibles

## Tests de validation

### Test 1 : Créer un client

**Requête** :
```http
POST http://localhost:8081/api/clients
Content-Type: application/json

{
  "nom": "Salma",
  "age": 22
}
```

**Réponse attendue** :
```json
{
  "id": 1,
  "nom": "Salma",
  "age": 22.0
}
```

**Notez l'ID retourné** (ex: `1`)

### Test 2 : Lister tous les clients

**Requête** :
```http
GET http://localhost:8081/api/clients
```

**Réponse attendue** :
```json
[
  {
    "id": 1,
    "nom": "Salma",
    "age": 22.0
  }
]
```

### Test 3 : Tester WebClient (SERVICE-CAR → SERVICE-CLIENT)

**Requête** :
```http
GET http://localhost:8082/api/test/client/1
```

**Réponse attendue** :
```json
{
  "id": 1,
  "nom": "Salma",
  "age": 22.0
}
```

**Si erreur** : Vérifier que :
- `@LoadBalanced` est présent sur `WebClient.Builder`
- `SERVICE-CLIENT` est bien enregistré dans Eureka
- La dépendance `spring-cloud-starter-loadbalancer` est présente

### Test 4 : Créer une voiture liée au client

**Requête** :
```http
POST http://localhost:8082/api/cars
Content-Type: application/json

{
  "marque": "Toyota",
  "modele": "Yaris",
  "clientId": 1
}
```

**Réponse attendue** :
```json
{
  "id": 1,
  "marque": "Toyota",
  "modele": "Yaris",
  "clientId": 1,
  "client": null
}
```

*(Note : `client` est null car il n'est pas enrichi lors de la création)*

### Test 5 : Lire les voitures enrichies

**Requête** :
```http
GET http://localhost:8082/api/cars
```

**Réponse attendue** :
```json
[
  {
    "id": 1,
    "marque": "Toyota",
    "modele": "Yaris",
    "clientId": 1,
    "client": {
      "id": 1,
      "nom": "Salma",
      "age": 22.0
    }
  }
]
```

**✅ Validation réussie** : Le champ `client` est enrichi avec les données du client depuis `SERVICE-CLIENT`

### Test 6 : Récupérer les voitures d'un client spécifique

**Requête** :
```http
GET http://localhost:8082/api/cars/byClient/1
```

**Réponse attendue** :
```json
[
  {
    "id": 1,
    "marque": "Toyota",
    "modele": "Yaris",
    "clientId": 1,
    "client": {
      "id": 1,
      "nom": "Salma",
      "age": 22.0
    }
  }
]
```

## Résumé du flux

1. **Eureka Server** : Centralise la découverte de services
2. **SERVICE-CLIENT** : Gère les clients (MySQL `clientservicedb`)
3. **SERVICE-CAR** : Gère les voitures (MySQL `carservicedb`)
4. **WebClient avec @LoadBalanced** : Permet à SERVICE-CAR d'appeler SERVICE-CLIENT par son nom Eureka
5. **Enrichissement** : Les voitures sont enrichies avec les données client lors de la lecture

## Dépannage

Pour un guide de dépannage complet et détaillé, consultez le fichier **`DEPANNAGE.md`**

### Erreurs les plus fréquentes

1. **No instances available for SERVICE-CLIENT**
   - Vérifier `@LoadBalanced` sur `WebClient.Builder`
   - Vérifier la dépendance `spring-cloud-starter-loadbalancer`
   - Vérifier que `SERVICE-CLIENT` est enregistré dans Eureka

2. **Service visible dans Eureka mais WebClient échoue**
   - Vérifier l'endpoint (`/api/clients/{id}`)
   - Vérifier les logs du service-client

3. **Problème MySQL au démarrage**
   - Vérifier que MySQL est démarré
   - Vérifier les credentials dans `application.yml`
   - Vérifier les droits de l'utilisateur MySQL

4. **404 sur endpoints**
   - Vérifier le `@RequestMapping` du controller
   - Vérifier le port (8081 vs 8082)
   - Vérifier la méthode HTTP (GET/POST)

