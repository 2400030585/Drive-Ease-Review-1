# DriveEase Fleet Lifecycle & Rental Asset Management Platform

> **Microservices-Based Commercial Fleet Telematics & Vehicle Rental Lifecycle Management System**  
> Built with **Spring Boot 3.2.5**, **Spring Cloud 2023.0.2**, **Netflix Eureka**, **Spring Cloud Gateway**, **OpenFeign**, **Spring Cloud LoadBalancer**, **PostgreSQL**, and **JWT Authentication**.

---

## 1. Project Overview & Business Value

**DriveEase** is an enterprise-grade microservice platform engineered for fleet rental companies to manage commercial vehicle lifecycles, monitor IoT telematics (mileage, fuel level, GPS locations), maintain vehicle states (`AVAILABLE`, `BOOKED`, `MAINTENANCE`, `IN_SERVICE`, `RETIRED`), and automate rental reservations with strict overlapping date conflict prevention.

### Architectural Highlights
- **Service Discovery**: Centralized Netflix Eureka Server on port `8761`.
- **Edge API Gateway**: Single point of entry on port `8080` handling reverse proxy routing, CORS preflight handling, load balancing, and centralized JWT authentication filter.
- **Microservices Isolation**: Decoupled `user-service`, `vehicle-service`, and `booking-service` adhering strictly to the **Database-per-Service** design pattern.
- **Inter-Service Communication**: Declarative REST communication via **Spring Cloud OpenFeign** with client-side load balancing via **Spring Cloud LoadBalancer**.
- **Stateless Authentication**: Token-based HMAC-SHA256 JWT authorization with role-based identity propagation (`X-User-Username`, `X-User-Role`).

---

## 2. Architecture Diagram

```mermaid
flowchart TD
    Client["Client / Postman / Web / Mobile App"] -->|HTTP / JSON + Bearer JWT| Gateway["Spring Cloud API Gateway<br/>Port: 8080<br/>(Global JwtFilter & CORS)"]

    subgraph ServiceRegistry ["Service Discovery & Registry"]
        Eureka["Netflix Eureka Server<br/>Port: 8761"]
    end

    Gateway -.->|Heartbeat & Discovery| Eureka
    Gateway -->|lb://user-service| UserService["User Service<br/>Port: 8081"]
    Gateway -->|lb://vehicle-service| VehicleService["Vehicle Service<br/>Port: 8082"]
    Gateway -->|lb://booking-service| BookingService["Booking Service<br/>Port: 8083"]

    UserService -.->|Register & Heartbeat| Eureka
    VehicleService -.->|Register & Heartbeat| Eureka
    BookingService -.->|Register & Heartbeat| Eureka

    BookingService -->|OpenFeign + LoadBalancer| VehicleService

    subgraph DatabaseLayer ["Database-per-Service (PostgreSQL)"]
        UserDB[("PostgreSQL<br/>fleet_user_db")]
        VehicleDB[("PostgreSQL<br/>fleet_vehicle_db")]
        BookingDB[("PostgreSQL<br/>fleet_booking_db")]
    end

    UserService --> UserDB
    VehicleService --> VehicleDB
    BookingService --> BookingDB
```

---

## 3. Implementation Verification Status of the 5 Services

| # | Service Name | Port | Database | Primary Responsibilities | Status |
|---|---|---|---|---|---|
| 1 | **`eureka-server`** | `8761` | None | Service Registry, heartbeat tracking, instance discovery | **100% Fully Implemented** (1/1 Tests Pass) |
| 2 | **`api-gateway`** | `8080` | None | Reverse proxy (`lb://`), global CORS, JWT Bearer verification filter, header mutation (`X-User-*`) | **100% Fully Implemented** (6/6 Tests Pass) |
| 3 | **`user-service`** | `8081` | `fleet_user_db` | User entity, BCrypt password hashing, login token generation, user CRUD, token validation | **100% Fully Implemented** (11/11 Tests Pass) |
| 4 | **`vehicle-service`** | `8082` | `fleet_vehicle_db` | Fleet inventory, telematics (mileage, fuel %, GPS hub), lifecycle status management, vehicle CRUD | **100% Fully Implemented** (6/6 Tests Pass) |
| 5 | **`booking-service`** | `8083` | `fleet_booking_db` | OpenFeign client to Vehicle Service, date overlap check query, auto status locking (`BOOKED`/`AVAILABLE`), rental pricing, return/cancel lifecycle | **100% Fully Implemented** (7/7 Tests Pass) |

> **Verification Result**: All **31 automated test cases** across all 5 services pass with 0 failures and 0 errors.

---

## 4. Technologies, Frameworks & Official Links

The project utilizes modern, production-grade cloud-native libraries and tools:

| Category | Technology | Version | Description & Official Documentation Link |
|---|---|---|---|
| **Language** | Java Development Kit (JDK) | `17` / `21` | Modern LTS Java runtime. [Java Documentation](https://docs.oracle.com/en/java/) |
| **Framework** | Spring Boot | `3.2.5` | Core microservice framework. [Spring Boot Reference](https://spring.io/projects/spring-boot) |
| **Cloud Suite** | Spring Cloud | `2023.0.2` (Leyton) | Distributed systems patterns toolkit. [Spring Cloud Documentation](https://spring.io/projects/spring-cloud) |
| **Service Discovery** | Spring Cloud Netflix Eureka | `4.1.1` | Service registration and heartbeat discovery server/client. [Eureka Documentation](https://spring.io/projects/spring-cloud-netflix) |
| **API Gateway** | Spring Cloud Gateway | `4.1.2` | Reactive non-blocking reverse proxy and routing gateway. [Gateway Reference](https://spring.io/projects/spring-cloud-gateway) |
| **Inter-Service REST** | Spring Cloud OpenFeign | `4.1.1` | Declarative REST client for inter-service RPC calls. [Spring Cloud OpenFeign](https://spring.io/projects/spring-cloud-openfeign) |
| **Load Balancer** | Spring Cloud LoadBalancer | `4.1.2` | Reactive client-side load balancer replacing Ribbon. [Spring Cloud LoadBalancer](https://docs.spring.io/spring-cloud-commons/reference/spring-cloud-commons/loadbalancer.html) |
| **Persistence / ORM** | Spring Data JPA / Hibernate | `6.4.4` | Repository abstraction over relational databases. [Spring Data JPA](https://spring.io/projects/spring-data-jpa) & [Hibernate ORM](https://hibernate.org/) |
| **Production Database** | PostgreSQL Driver | `42.6.2` | High-performance open-source relational database. [PostgreSQL Documentation](https://www.postgresql.org/docs/) |
| **In-Memory Database** | H2 Database | `2.2.224` | Isolated fast in-memory database used for unit and integration testing. [H2 Database](https://www.h2database.com/) |
| **Security & Hashing** | Spring Security Crypto | `6.2.4` | Salting and hashing engine for BCrypt passwords. [Spring Security Reference](https://docs.spring.io/spring-security/reference/) |
| **JWT Library** | Java JWT (JJWT) | `0.12.5` | JJWT `jjwt-api`, `jjwt-impl`, and `jjwt-jackson` for HMAC-SHA256 token creation and parsing. [JJWT GitHub Repo](https://github.com/jwtk/jjwt) |
| **Monitoring** | Spring Boot Actuator | `3.2.5` | Health, metrics, and application readiness probes (`/actuator/health`). [Actuator Guide](https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html) |
| **Build Tool** | Apache Maven & Maven Wrapper | `3.x` | Dependency management and build lifecycle automation. [Apache Maven](https://maven.apache.org/) |
| **Testing** | JUnit 5 & Mockito | `5.10.2` | Unit, repository `@DataJpaTest`, and MockMvc workflow testing. [JUnit 5 Guide](https://junit.org/junit5/) |
| **API Testing** | Postman | `v10+` | REST testing suite, environment management, and automation. [Postman Documentation](https://learning.postman.com/) |

---

## 5. How to Implement JWT (Step-by-Step Guide)

JSON Web Tokens (JWT) provide **stateless, cryptographically tamper-proof authentication**. In DriveEase, JWT authentication is implemented using a **Gateway-Centric Token Offloading Pattern**:

```
[Client] 
   │
   ├─ 1. POST /api/users/login (username, password)
   │     └─► [User Service] validates BCrypt password, signs JWT with secret key, returns token.
   │
   ├─ 2. Subsequent requests: GET /api/vehicles (Header: "Authorization: Bearer <token>")
   │     └─► [API Gateway JwtFilter]
   │           ├─ Validates HMAC-SHA256 signature and token expiry.
   │           ├─ Extracts 'sub' (username) and 'role' claims.
   │           └─ Injects 'X-User-Username' and 'X-User-Role' headers into downstream request.
   │
   └─► Downstream services (vehicle-service, booking-service) read headers without re-querying the user DB!
```

### Step 1: Add JJWT Dependencies in `pom.xml`
In `user-service/pom.xml` and `api-gateway/pom.xml`:
```xml
<properties>
    <jjwt.version>0.12.5</jjwt.version>
</properties>

<dependencies>
    <!-- JJWT API -->
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>${jjwt.version}</version>
    </dependency>
    <!-- JJWT Implementation -->
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>${jjwt.version}</version>
        <scope>runtime</scope>
    </dependency>
    <!-- JJWT Jackson JSON parser -->
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>${jjwt.version}</version>
        <scope>runtime</scope>
    </dependency>
</dependencies>
```

### Step 2: Minting JWTs in `user-service` (`JwtUtil.java`)
A cryptographic 256-bit HMAC key signs the token containing claims:
```java
package com.fleet.user.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class JwtUtil {
    private static final String SECRET = "FleetLifecycleSecretKeyForJWTAuthentication2026";
    private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

    public static String generateToken(String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60)) // 1 hour validity
                .signWith(KEY)
                .compact();
    }
}
```

### Step 3: Authenticating and Returning JWT (`UserController.java`)
When a user logs in, BCrypt checks the password hash. Upon match, a JWT is generated:
```java
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody User request) {
    User user = repository.findByUsername(request.getUsername().trim()).orElse(null);
    if (user == null || !encoder.matches(request.getPassword(), user.getPassword())) {
        return ResponseEntity.status(401).body("Invalid username or password");
    }
    String token = JwtUtil.generateToken(user.getUsername(), user.getRole());
    return ResponseEntity.ok(Map.of(
        "token", token,
        "id", user.getId(),
        "username", user.getUsername(),
        "role", user.getRole()
    ));
}
```

### Step 4: Intercepting and Validating at the Edge (`JwtFilter.java` in `api-gateway`)
The API Gateway inspects every incoming request:
1. Skips public endpoints (`/api/users/register`, `/api/users/login`, `/demo`, CORS preflight `OPTIONS`).
2. Checks for `Authorization: Bearer <token>`.
3. Verifies cryptographic signature with `KEY` and ensures token is not expired.
4. Mutates the request to pass user identity downstream:
```java
Claims claims = Jwts.parser()
        .verifyWith(KEY)
        .build()
        .parseSignedClaims(token)
        .getPayload();

String username = claims.getSubject();
String role = claims.get("role", String.class);

ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
        .header("X-User-Username", username != null ? username : "")
        .header("X-User-Role", role != null ? role : "")
        .build();

return chain.filter(exchange.mutate().request(mutatedRequest).build());
```

---

## 6. How to Use Postman (Complete Guide)

A pre-configured, ready-to-import Postman collection is included in the project root:  
📂 **[`DriveEase_Postman_Collection.json`](file:///c:/Users/abhil/Downloads/SDPWORKSSPACE/backend/DriveEase_Postman_Collection.json)**

### Step 1: Import the Collection
1. Open **Postman**.
2. Click the **Import** button in the top-left corner.
3. Drag & drop `DriveEase_Postman_Collection.json` or browse to `c:\Users\abhil\Downloads\SDPWORKSSPACE\backend\DriveEase_Postman_Collection.json`.
4. Click **Import**. You will see the folder `DriveEase Fleet Microservices API`.

### Step 2: Configure Collection Variables
The collection defines two variables:
- `baseUrl`: Defaults to `http://localhost:8080` (API Gateway).
- `token`: Automatically populated upon successful login!

### Step 3: Automatic Token Capture (The "Tests" Script Secret)
In Postman, under the **"Login (Auto-captures JWT Token)"** request `Tests` tab, the following script saves your JWT automatically:
```javascript
var jsonData = pm.response.json();
if (jsonData.token) {
    pm.collectionVariables.set("token", jsonData.token);
    console.log("Captured JWT Token: " + jsonData.token);
}
```
All subsequent requests in the collection have their `Authorization` header pre-configured to:
```
Authorization: Bearer {{token}}
```
You **never have to copy-paste tokens manually**!

---

## 7. Complete End-to-End Testing Workflow

Follow this sequence to test the entire system in Postman or cURL:

### Step 1: Register Users
**Endpoint**: `POST http://localhost:8080/api/users/register`  
**Headers**: `Content-Type: application/json`  
**Body**:
```json
{
  "username": "fleet_manager_1",
  "password": "Password@2026",
  "role": "FLEET_MANAGER",
  "fullName": "Alice Smith",
  "email": "alice@driveease.com"
}
```
*Response*: `HTTP 200 OK` with user ID, username, and role.

---

### Step 2: Login and Get Token
**Endpoint**: `POST http://localhost:8080/api/users/login`  
**Headers**: `Content-Type: application/json`  
**Body**:
```json
{
  "username": "fleet_manager_1",
  "password": "Password@2026"
}
```
*Response*:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJmbGVldF9tYW5hZ2VyXzEiLCJyb2xlIjoiRkxFRVRfTUFOQUdFUiIsImlhdCI6MTc5MzI5NTQ1NiwiZXhwIjoxNzkzMjk5MDU2fQ...",
  "id": 1,
  "username": "fleet_manager_1",
  "role": "FLEET_MANAGER"
}
```

---

### Step 3: Add Vehicles to Fleet
**Endpoint**: `POST http://localhost:8080/api/vehicles`  
**Headers**:  
- `Authorization: Bearer {{token}}`  
- `Content-Type: application/json`  

**Body**:
```json
{
  "registrationNumber": "KA-05-EV-9900",
  "model": "Tesla Model Y Performance",
  "category": "ELECTRIC",
  "status": "AVAILABLE",
  "dailyRate": 120.0,
  "mileage": 4200.0,
  "fuelLevel": 100,
  "location": "Airport Terminal 2",
  "lastServiceDate": "2026-10-15"
}
```

---

### Step 4: Query Available Vehicles
**Endpoint**: `GET http://localhost:8080/api/vehicles/available`  
**Headers**: `Authorization: Bearer {{token}}`  
*Response*: Returns all vehicles where `status = "AVAILABLE"`.

---

### Step 5: Create a Booking (Locks Vehicle)
**Endpoint**: `POST http://localhost:8080/api/bookings`  
**Headers**:  
- `Authorization: Bearer {{token}}`  
- `Content-Type: application/json`  

**Body**:
```json
{
  "userId": 1,
  "vehicleId": 1,
  "startDate": "2026-11-01",
  "endDate": "2026-11-05",
  "pickupLocation": "Airport Terminal 2",
  "returnLocation": "City Center Hub"
}
```
*Effects*:
- Total cost is automatically calculated: `(5 days) * $120.0 = $600.0`.
- Booking status is set to `CONFIRMED`.
- **OpenFeign client automatically updates Vehicle status to `BOOKED`** in `vehicle-service`.

---

### Step 6: Test Overlap Conflict Rejection
**Endpoint**: `POST http://localhost:8080/api/bookings`  
**Headers**: `Authorization: Bearer {{token}}`  
**Body**:
```json
{
  "userId": 2,
  "vehicleId": 1,
  "startDate": "2026-11-03",
  "endDate": "2026-11-08"
}
```
*Response*:
```
HTTP 400 Bad Request
"Vehicle already booked for these dates"
```

---

### Step 7: Update IoT Telematics
**Endpoint**: `PUT http://localhost:8080/api/vehicles/1/telematics?mileage=4550.0&fuelLevel=85&location=City+Center+Hub`  
**Headers**: `Authorization: Bearer {{token}}`  
*Response*: Returns updated vehicle with new mileage, fuel percentage, and current GPS station.

---

### Step 8: Return Vehicle (Lifecycle Completion)
**Endpoint**: `PUT http://localhost:8080/api/bookings/1/return`  
**Headers**: `Authorization: Bearer {{token}}`  
*Effects*:
- Booking status changes to `RETURNED`.
- `returnedDate` set to current date.
- **Vehicle status automatically transitions back to `AVAILABLE`** via Feign client.

---

## 8. Complete API Reference

### User Service (`/api/users/**`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/users/demo` | Microservice liveness health check | No |
| `POST` | `/api/users/register` | Register new user account | No |
| `POST` | `/api/users/login` | Authenticate user & receive JWT token | No |
| `GET` | `/api/users/validate` | Verify validity of Bearer token | Yes |
| `GET` | `/api/users` | List all registered users (passwords omitted) | Yes |
| `GET` | `/api/users/{id}` | Retrieve specific user by ID | Yes |
| `GET` | `/api/users/by-username/{username}` | Retrieve user profile by username | Yes |
| `PUT` | `/api/users/{id}` | Update user details, credentials, or role | Yes |
| `DELETE` | `/api/users/{id}` | Delete user account | Yes |

### Vehicle Service (`/api/vehicles/**`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/vehicles/demo` | Microservice liveness health check | No |
| `POST` | `/api/vehicles` | Add new vehicle with telematics | Yes |
| `GET` | `/api/vehicles` | Query all fleet (filters: `?status=...&category=...`) | Yes |
| `GET` | `/api/vehicles/{id}` | Retrieve vehicle details | Yes |
| `GET` | `/api/vehicles/available` | Quick query for available vehicles | Yes |
| `GET` | `/api/vehicles/category/{category}` | Filter fleet by category (`ELECTRIC`, `SUV`, `SEDAN`) | Yes |
| `PUT` | `/api/vehicles/{id}` | Update vehicle specs, rate, or model | Yes |
| `PUT` | `/api/vehicles/{id}/status` | Update vehicle state (`AVAILABLE`, `BOOKED`, `MAINTENANCE`) | Yes |
| `PUT` | `/api/vehicles/{id}/telematics` | Telematics updates (`mileage`, `fuelLevel`, `location`) | Yes |
| `DELETE` | `/api/vehicles/{id}` | Remove vehicle from fleet | Yes |

### Booking Service (`/api/bookings/**`)
| Method | Endpoint | Description | Auth Required |
|---|---|---|---|
| `GET` | `/api/bookings/demo` | Microservice liveness health check | No |
| `POST` | `/api/bookings` | Create reservation (overlap validation & auto-locks vehicle) | Yes |
| `GET` | `/api/bookings` | List all bookings (filter: `?status=...`) | Yes |
| `GET` | `/api/bookings/{id}` | Get booking details | Yes |
| `GET` | `/api/bookings/user/{userId}` | Get booking history for specific customer | Yes |
| `GET` | `/api/bookings/vehicle/{vehicleId}` | Get reservation logs for a vehicle | Yes |
| `PUT` | `/api/bookings/{id}` | Update dates/locations (with re-calculated costs & overlap check)| Yes |
| `PUT` | `/api/bookings/{id}/return` | Process return lifecycle (transitions vehicle to `AVAILABLE`) | Yes |
| `PUT` | `/api/bookings/{id}/cancel` | Cancel reservation (releases vehicle to `AVAILABLE`) | Yes |
| `DELETE` | `/api/bookings/{id}` | Delete reservation record | Yes |

---

## 9. How to Run Locally

### Prerequisites
1. **JDK 17 or JDK 21** installed (`java -version`).
2. **PostgreSQL** installed and running on default port `5432`.

### Step 1: Initialize PostgreSQL Databases
Open `psql` or **pgAdmin** and run:
```sql
CREATE DATABASE fleet_user_db;
CREATE DATABASE fleet_vehicle_db;
CREATE DATABASE fleet_booking_db;
```
*(Default credentials configured in `application.properties`: user `postgres`, password `root`)*

### Step 2: Start Services in Sequential Order
Open 5 separate terminal tabs and run each service:

```bash
# Terminal 1: Service Registry (Eureka Server)
cd eureka-server
./mvnw spring-boot:run
# Dashboard: http://localhost:8761

# Terminal 2: Edge Routing & Security (API Gateway)
cd api-gateway
./mvnw spring-boot:run
# Gateway URL: http://localhost:8080

# Terminal 3: User Authentication Service
cd user-service
./mvnw spring-boot:run
# Port: 8081

# Terminal 4: Fleet Telematics & Vehicle Service
cd vehicle-service
./mvnw spring-boot:run
# Port: 8082

# Terminal 5: Rental Duration & Booking Service
cd booking-service
./mvnw spring-boot:run
# Port: 8083
```

### Step 3: Run Automated Test Suites
To verify all 31 tests independently:
```powershell
cd eureka-server;   ./mvnw test
cd ../api-gateway;  ./mvnw test
cd ../user-service; ./mvnw test
cd ../vehicle-service; ./mvnw test
cd ../booking-service; ./mvnw test
```

---

## 10. Summary & Architecture Compliance

- **Loose Coupling**: Every service manages its own database schema without cross-database foreign keys.
- **High Availability & Discovery**: Dynamic client registration and heartbeat health via Netflix Eureka.
- **Client-Side Load Balancing**: Declarative OpenFeign calls between `booking-service` and `vehicle-service` backed by Spring Cloud LoadBalancer.
- **Edge Security**: Centralized JWT signature verification with header identity mutation at the API Gateway.
- **Robust Quality**: 100% test pass rate across unit tests, JPA repositories with H2 in-memory databases, and end-to-end booking lifecycle workflow tests.

