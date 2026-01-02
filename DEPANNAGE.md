# Guide de Dépannage - Architecture Microservices Eureka

## 6.1 No instances available for SERVICE-CLIENT

### Symptôme
```
org.springframework.web.reactive.function.client.WebClientException: 
No instances available for SERVICE-CLIENT
```

### Causes probables et solutions

#### 1. @LoadBalanced absent sur WebClient.Builder

**Vérification** : Ouvrir `service-car/src/main/java/com/example/car/config/WebClientConfig.java`

**Code correct** :
```java
@Configuration
public class WebClientConfig {
    @Bean
    @LoadBalanced  // ← OBLIGATOIRE
    public WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
```

**Solution** : Ajouter l'annotation `@LoadBalanced` sur le bean `WebClient.Builder`

---

#### 2. Dépendance LoadBalancer absente

**Vérification** : Ouvrir `service-car/pom.xml`

**Dépendance requise** :
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
```

**Solution** : 
- Vérifier que la dépendance est présente dans `pom.xml`
- Si absente, l'ajouter dans la section `<dependencies>`
- Recompiler : `mvn clean install`

---

#### 3. SERVICE-CLIENT non enregistré dans Eureka

**Vérification** : Ouvrir http://localhost:8761 (dashboard Eureka)

**Problèmes possibles** :

##### a) Eureka Client absent dans service-client

**Vérification** : `service-client/pom.xml`

**Dépendance requise** :
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
```

**Solution** : Ajouter la dépendance si absente

---

##### b) Annotation @EnableEurekaClient manquante

**Vérification** : `service-client/src/main/java/com/example/client/ClientServiceApplication.java`

**Code correct** :
```java
@SpringBootApplication
@EnableEurekaClient  // ← OBLIGATOIRE
public class ClientServiceApplication {
    // ...
}
```

**Solution** : Ajouter `@EnableEurekaClient` sur la classe principale

---

##### c) Mauvais defaultZone dans application.yml

**Vérification** : `service-client/src/main/resources/application.yml`

**Configuration correcte** :
```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka
```

**Vérifications** :
- ✅ Port 8761 correspond au port d'Eureka Server
- ✅ Pas de `/` à la fin (ou avec `/` selon version)
- ✅ `localhost` correct (ou IP si serveur distant)
- ✅ Eureka Server est démarré avant service-client

**Solution** : Corriger l'URL dans `application.yml` et redémarrer service-client

---

##### d) Nom du service incorrect

**Vérification** : `service-client/src/main/resources/application.yml`

**Configuration correcte** :
```yaml
spring:
  application:
    name: SERVICE-CLIENT  # ← Doit correspondre exactement
```

**Dans ClientApi** : `http://SERVICE-CLIENT/api/clients/...`

**Solution** : Vérifier que le nom dans `application.yml` correspond exactement à celui utilisé dans l'URI WebClient

---

## 6.2 Service visible dans Eureka mais WebClient échoue

### Symptôme
- ✅ SERVICE-CLIENT visible dans le dashboard Eureka (http://localhost:8761)
- ❌ Appel WebClient échoue (404, 500, timeout, etc.)

### Causes probables et solutions

#### 1. Endpoint incorrect

**Vérification** : Comparer l'URI dans `ClientApi` avec les endpoints réels

**Dans ClientApi** (`service-car/src/main/java/com/example/car/services/ClientApi.java`) :
```java
.uri("http://SERVICE-CLIENT/api/clients/" + id)
```

**Dans ClientController** (`service-client/src/main/java/com/example/client/web/ClientController.java`) :
```java
@RestController
@RequestMapping("/api/clients")  // ← Doit correspondre
public class ClientController {
    @GetMapping("/{id}")  // ← Doit correspondre
    public Client findById(@PathVariable Long id) {
        // ...
    }
}
```

**Vérifications** :
- ✅ `/api/clients` correspond au `@RequestMapping`
- ✅ `/{id}` correspond au `@GetMapping`
- ✅ Pas de `/` en trop dans l'URI

**Solution** : Corriger l'URI dans `ClientApi` pour correspondre exactement aux endpoints

---

#### 2. Service-client démarré mais crash (logs)

**Vérification** : Consulter les logs de service-client

**Erreurs courantes** :
- Erreur de connexion MySQL
- Port déjà utilisé
- Exception au démarrage

**Solution** :
```bash
# Vérifier les logs
cd service-client
mvn spring-boot:run
# Observer les erreurs dans la console
```

**Actions** :
- Corriger l'erreur identifiée
- Redémarrer le service
- Vérifier dans Eureka que le service est bien enregistré

---

#### 3. Proxy/VPN/Hosts (rare en local)

**Symptôme** : Timeout ou erreur de connexion

**Vérification** :
```bash
# Tester directement l'endpoint
curl http://localhost:8081/api/clients/1
```

**Solution** :
- Désactiver temporairement proxy/VPN
- Vérifier le fichier `hosts` (Windows: `C:\Windows\System32\drivers\etc\hosts`)
- Utiliser `127.0.0.1` au lieu de `localhost` si nécessaire

---

## 6.3 Problème MySQL au démarrage

### Symptôme
```
com.mysql.cj.jdbc.exceptions.CommunicationsException: 
Communications link failure
```

ou

```
Access denied for user 'root'@'localhost'
```

### Causes probables et solutions

#### 1. MySQL arrêté

**Vérification** :
```bash
# Windows
net start MySQL80
# ou vérifier dans Services (services.msc)

# Linux/Mac
sudo systemctl status mysql
# ou
sudo service mysql status
```

**Solution** : Démarrer MySQL

---

#### 2. Mauvais password

**Vérification** : `application.yml` dans service-client ou service-car

**Configuration** :
```yaml
spring:
  datasource:
    username: root
    password:  # ← Vérifier ici
```

**Solution** :
- Si MySQL a un mot de passe, l'ajouter dans `application.yml`
- Si mot de passe oublié, réinitialiser MySQL :
  ```sql
  ALTER USER 'root'@'localhost' IDENTIFIED BY 'nouveau_mot_de_passe';
  ```

---

#### 3. Base non créée et droit insuffisant

**Symptôme** : 
```
Access denied for user 'root'@'localhost' to database 'clientservicedb'
```

**Vérification** : Droits MySQL de l'utilisateur

**Solution** :
```sql
-- Se connecter à MySQL en tant qu'administrateur
mysql -u root -p

-- Accorder tous les droits
GRANT ALL PRIVILEGES ON *.* TO 'root'@'localhost';
FLUSH PRIVILEGES;

-- Ou créer la base manuellement
CREATE DATABASE IF NOT EXISTS clientservicedb;
CREATE DATABASE IF NOT EXISTS carservicedb;
```

**Note** : Même si `createDatabaseIfNotExist=true` est dans l'URL, l'utilisateur doit avoir le droit `CREATE DATABASE`

---

#### 4. Port MySQL incorrect

**Vérification** : Port par défaut MySQL = 3306

**Configuration** :
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/clientservicedb?createDatabaseIfNotExist=true
    #                                    ^^^^
    #                                    Vérifier le port
```

**Solution** : Vérifier le port MySQL et corriger dans `application.yml`

---

## 6.4 404 sur endpoints

### Symptôme
```
404 Not Found
```

### Causes probables et solutions

#### 1. Chemin controller incorrect (@RequestMapping)

**Vérification** : Comparer l'URL appelée avec `@RequestMapping`

**Exemple** :
```java
@RestController
@RequestMapping("/api/clients")  // ← Base URL
public class ClientController {
    @GetMapping  // ← Endpoint complet : /api/clients
    public List<Client> findAll() { ... }
    
    @GetMapping("/{id}")  // ← Endpoint complet : /api/clients/{id}
    public Client findById(@PathVariable Long id) { ... }
}
```

**URLs correctes** :
- ✅ `GET http://localhost:8081/api/clients`
- ✅ `GET http://localhost:8081/api/clients/1`
- ❌ `GET http://localhost:8081/clients` (manque `/api`)
- ❌ `GET http://localhost:8081/api/client` (manque le `s`)

**Solution** : Vérifier et corriger le `@RequestMapping` ou l'URL appelée

---

#### 2. Erreur de port (8081 vs 8082)

**Vérification** : Vérifier le port dans `application.yml` et l'URL appelée

**Services** :
- `SERVICE-CLIENT` : Port **8081**
- `SERVICE-CAR` : Port **8082**

**URLs correctes** :
- ✅ `http://localhost:8081/api/clients` (SERVICE-CLIENT)
- ✅ `http://localhost:8082/api/cars` (SERVICE-CAR)
- ❌ `http://localhost:8082/api/clients` (mauvais port)
- ❌ `http://localhost:8081/api/cars` (mauvais port)

**Solution** : Vérifier le port dans l'URL et dans `application.yml`

---

#### 3. Service non démarré

**Vérification** : Vérifier que le service est bien démarré

**Solution** :
```bash
# Vérifier les processus
# Windows
netstat -ano | findstr :8081
netstat -ano | findstr :8082

# Linux/Mac
lsof -i :8081
lsof -i :8082
```

**Si le service n'est pas démarré** :
```bash
cd service-client  # ou service-car
mvn spring-boot:run
```

---

#### 4. Méthode HTTP incorrecte

**Vérification** : Comparer la méthode HTTP avec l'annotation

**Exemples** :
```java
@GetMapping  // ← Requiert GET
public List<Client> findAll() { ... }

@PostMapping  // ← Requiert POST
public Client save(@RequestBody Client c) { ... }
```

**Requêtes correctes** :
- ✅ `GET http://localhost:8081/api/clients` → `@GetMapping`
- ✅ `POST http://localhost:8081/api/clients` → `@PostMapping`
- ❌ `POST http://localhost:8081/api/clients` → `@GetMapping` (erreur 405 Method Not Allowed)

**Solution** : Utiliser la bonne méthode HTTP (GET, POST, PUT, DELETE)

---

## Checklist de dépannage rapide

### Avant de commencer
- [ ] MySQL est démarré
- [ ] Eureka Server est démarré (port 8761)
- [ ] Les services sont démarrés dans le bon ordre

### Si WebClient échoue
- [ ] `@LoadBalanced` présent sur `WebClient.Builder`
- [ ] Dépendance `spring-cloud-starter-loadbalancer` présente
- [ ] Service visible dans Eureka dashboard
- [ ] Nom du service correspond (`SERVICE-CLIENT` vs `service-client`)
- [ ] URI correcte dans `ClientApi`

### Si MySQL échoue
- [ ] MySQL démarré
- [ ] Credentials corrects dans `application.yml`
- [ ] Port MySQL correct (3306)
- [ ] Droits suffisants pour créer des bases

### Si 404
- [ ] Service démarré
- [ ] Port correct dans l'URL
- [ ] `@RequestMapping` correspond à l'URL
- [ ] Méthode HTTP correcte (GET/POST)

---

## Commandes utiles

### Vérifier les ports utilisés
```bash
# Windows
netstat -ano | findstr :8081
netstat -ano | findstr :8082
netstat -ano | findstr :8761

# Linux/Mac
lsof -i :8081
lsof -i :8082
lsof -i :8761
```

### Tester les endpoints directement
```bash
# Windows (PowerShell)
Invoke-WebRequest -Uri "http://localhost:8081/api/clients" -Method GET

# Linux/Mac
curl http://localhost:8081/api/clients
```

### Vérifier les logs
```bash
# Dans chaque service
cd service-client  # ou service-car
mvn spring-boot:run
# Observer les logs dans la console
```

