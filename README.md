# AikyaService

AikyaService is a Spring Boot-based microservice designed for single identification and authentication. It leverages modern Java (version 17), Spring Cloud, and a variety of supporting libraries to provide secure, scalable, and cloud-ready identity management features.

## Features
- **User Authentication & Authorization**: Uses Spring Security for robust security mechanisms.
- **JWT Support**: Handles JSON Web Tokens for stateless authentication.
- **API Documentation**: Integrated with OpenAPI (Swagger UI) for interactive API docs.
- **Validation**: Input validation using Spring Boot starter validation.
- **Reactive Programming**: Supports WebFlux for reactive REST APIs.
- **Service Discovery**: Eureka client for microservice registration and discovery.
- **Centralized Configuration**: Integrates with Spring Cloud Config.
- **Kafka Integration**: Supports event-driven architecture with Kafka.
- **AOP & Monitoring**: Uses Spring AOP and Actuator for monitoring and cross-cutting concerns.
- **Lombok**: Reduces boilerplate code (optional, not included in final build).
- **Elastic APM**: Application performance monitoring integration.

## Project Structure
```
AikyaService/
├── src/main/java/com/rishian/aikya/
│   ├── config/         # Security, Kafka, and other configurations
│   ├── constants/      # Application constants
│   ├── controller/     # REST controllers
│   ├── dto/            # Data Transfer Objects
│   ├── exceptions/     # Global exception handling
│   ├── helper/         # Helper classes (e.g., JWT helpers)
│   ├── service/        # Service interfaces and implementations
│   └── util/           # Utility classes
├── src/main/resources/
│   └── application.properties
├── pom.xml             # Maven build configuration
└── Dockerfile          # Containerization support
```

## Build & Run
### Prerequisites
- Java 17+
- Maven 3.6+

### Build
```sh
mvn clean package
```

### Run
```sh
java -jar target/identity-server.jar
```

## Configuration
Application properties can be set in `src/main/resources/application.properties` or managed centrally via Spring Cloud Config.

## API Documentation
After running the service, access Swagger UI at:
```
http://localhost:8080/swagger-ui.html
```

## Testing
Unit and integration tests are located under `src/test/java/`. To run tests:
```sh
mvn test
```

## Notes
- The `/target/generated-sources/annotations` directory is created by Maven for annotation processing. It can be ignored in version control.
- Lombok is marked as optional and excluded from the final build.

## License
This project is proprietary. All rights reserved.
