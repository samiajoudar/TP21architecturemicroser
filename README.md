# Architecture Microservices avec Eureka

Ce projet implémente une architecture de microservices utilisant Netflix Eureka comme serveur de découverte de services.

## Structure du projet

```
microservices-parent/
├── eureka-server/          # Serveur de découverte Eureka
├── service-client/         # Microservice Client (port 8081)
├── service-product/        # Microservice Product (port 8082)
└── service-car/           # Microservice Car (port 8082)
```

## Prérequis

- Java 17 ou supérieur
- Maven 3.6+
- MySQL Server
  - Base de données `clientservicedb` (pour service-client, créée automatiquement)
  - Base de données `carservicedb` (pour service-car, créée automatiquement)
  - Utilisateur : `root`
  - Mot de passe : (vide par défaut, modifiable dans application.yml)

## Démarrage

### 1. Démarrer Eureka Server

```bash
cd eureka-server
mvn spring-boot:run
```

Le dashboard Eureka sera accessible à : **http://localhost:8761**

### 2. Démarrer Service Product

```bash
cd service-product
mvn spring-boot:run
```

Service disponible sur : **http://localhost:8082**

### 3. Démarrer Service Client

```bash
cd service-client
mvn spring-boot:run
```

Service disponible sur : **http://localhost:8081**

### 4. Démarrer Service Car

```bash
cd service-car
mvn spring-boot:run
```

Service disponible sur : **http://localhost:8082**

**Note** : Le port 8082 est partagé avec service-product. Si vous voulez les lancer en même temps, modifiez le port de l'un d'eux dans `application.yml`.

## Endpoints de test

### Service Client (SERVICE-CLIENT)
- `GET http://localhost:8081/api/clients` - Liste tous les clients
- `GET http://localhost:8081/api/clients/{id}` - Récupère un client par ID
- `POST http://localhost:8081/api/clients` - Crée un nouveau client
  - Body JSON: `{ "nom": "Ahmed", "age": 30 }`

### Service Product
- `GET http://localhost:8082/api/products/info` - Informations du service product
- `GET http://localhost:8082/api/products/list` - Liste des produits

### Service Car (SERVICE-CAR)
- `GET http://localhost:8082/api/test/client/{id}` - Test WebClient : récupère un client depuis SERVICE-CLIENT
- `POST http://localhost:8082/api/cars` - Crée une nouvelle voiture
  - Body JSON: `{ "marque": "Toyota", "modele": "Corolla", "clientId": 1 }`
- `GET http://localhost:8082/api/cars` - Liste toutes les voitures (enrichies avec les données client)
- `GET http://localhost:8082/api/cars/byClient/{clientId}` - Liste les voitures d'un client spécifique

## Fonctionnalités

1. **Eureka Server** : Serveur de découverte centralisé
   - Port : 8761
   - Dashboard : http://localhost:8761
   - Configuration dans `application.yml`

2. **Eureka Clients** : Microservices enregistrés
   - `SERVICE-CLIENT` : Port 8081 (avec MySQL, JPA)
   - `SERVICE-CAR` : Port 8082 (avec MySQL, JPA, WebClient)
   - `service-product` : Port 8082
   - Auto-enregistrement auprès d'Eureka

3. **WebClient avec LoadBalancer** : Communication entre services
   - Utilisation du nom de service Eureka (`SERVICE-CLIENT`, `service-product`)
   - Résolution automatique via Eureka
   - Load balancing automatique
   - Exemple : SERVICE-CAR appelle SERVICE-CLIENT via `http://SERVICE-CLIENT/api/clients/{id}`

## Configuration

Tous les fichiers de configuration utilisent `application.yml` (format YAML) :
- `eureka-server/src/main/resources/application.yml`
- `service-client/src/main/resources/application.yml`
- `service-product/src/main/resources/application.yml`
- `service-car/src/main/resources/application.yml`

## Documentation

- **`GUIDE_TEST.md`** : Guide complet de test avec scénarios étape par étape
- **`DEPANNAGE.md`** : Guide de dépannage détaillé pour les 4 erreurs les plus fréquentes

## Test progressif

1. **Vérifier le dashboard Eureka** : http://localhost:8761
   - Section "Instances currently registered" doit contenir `SERVICE-CLIENT`

2. **Tester l'API Client** :
   ```bash
   # Créer un client
   POST http://localhost:8081/api/clients
   Body: { "nom": "Ahmed", "age": 30 }
   
   # Lister tous les clients
   GET http://localhost:8081/api/clients
   
   # Récupérer un client par ID
   GET http://localhost:8081/api/clients/1
   ```

3. **Tester WebClient (SERVICE-CAR → SERVICE-CLIENT)** :
   ```bash
   # D'abord créer un client dans SERVICE-CLIENT
   POST http://localhost:8081/api/clients
   Body: { "nom": "Ahmed", "age": 30 }
   # Notez l'ID retourné (ex: 1)
   
   # Tester l'appel depuis SERVICE-CAR
   GET http://localhost:8082/api/test/client/1
   # Doit retourner les données du client depuis SERVICE-CLIENT
   ```

4. **Tester l'enrichissement Car + Client** :
   ```bash
   # Créer une voiture liée à un client
   POST http://localhost:8082/api/cars
   Body: { "marque": "Toyota", "modele": "Corolla", "clientId": 1 }
   
   # Récupérer toutes les voitures (enrichies avec client)
   GET http://localhost:8082/api/cars
   
   # Récupérer les voitures d'un client spécifique
   GET http://localhost:8082/api/cars/byClient/1
   ```

