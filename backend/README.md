# Lusan POS Backend

A Spring Boot application for managing point-of-sale operations, including inventory management, invoice processing, and user authentication.

## Features
- RESTful API endpoints for inventory management
- Invoice generation and fiscal processing
- User authentication and authorization
- Data seeding for initial setup

## Setup Instructions

1. Clone the repository:
```bash
git clone https://github.com/your-username/springboot-bootcamp-lusan-pos-backend.git
cd lusan-pos-backend
```

2. Install dependencies:
```bash
mvn clean install
```

3. Run the application:
```bash
mvn spring-boot:run
```

4. Access the application at:
```
http://localhost:8383
```

## Configuration Details

### Database Setup
```properties
# application.properties
spring.datasource.url=jdbc:mysql://localhost:3306/lusan_pos
spring.datasource.username=pos_user
spring.datasource.password=secure_password
spring.jpa.hibernate.ddl-auto=update
```

### Fiscal Service Configuration
```java
// SiatProperties.java
@Configuration
public class SiatProperties {
    @Value("${fiscal.url}")
    private String siatServiceUrl = "https://siat.example.com/ws";

    @Value("${fiscal.user}")
    private String siatUser = "pos_user";

    @Value("${fiscal.password}")
    private String siatPassword = "secure_pass";

    @Value("${fiscal.cert.path}")
    private String certPath = "/path/to/cert.p12";
}
```

### CORS Settings
```java
// CorsConfig.java
@Configuration
public class CorsConfig {
    @Bean
    public CorsConfiguration corsConfiguration() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowCredentials(true);
        config.setAllowedOrigins(Arrays.asList("https://lusan-pos.com"));
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        return config;
    }
}
```

### Security Configuration
```java
// P12KeyStoreConfig.java
@Configuration
public class P12KeyStoreConfig {
    @Bean
    public KeyStore keyStore(@Value("${keystore.path}") String path) throws Exception {
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream ins = new FileInputStream(path)) {
            keyStore.load(ins, "keystore_password".toCharArray());
        }
        return keyStore;
    }
}
```

## Environment Configuration

### Development (dev)
```properties
# application-dev.properties
spring.datasource.url=jdbc:h2:mem:lusandb
spring.datasource.username=sa
spring.datasource.password=
spring.h2.console.enabled=true
spring.jpa.hibernate.ddl-auto=create-drop
```

### Production (pro)
```properties
# application-pro.properties
spring.datasource.url=jdbc:postgresql://localhost:5432/lusan_pos
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASS}
spring.jpa.hibernate.ddl-auto=validate
siat.url=${SIAT_URL:${siat.url-piloto}}
```

### Staging Recommendations

While we don't have a formal staging profile yet, here's how we recommend setting up for staging environments:
- Use the same production-like configuration with PostgreSQL
- Use staging-specific database credentials
- Point SIAT service URLs to staging endpoints
- Enable all features including Flyway migrations

Example staging profile:
```properties
# staging-specific overrides
spring.datasource.url=jdbc:postgresql://staging-db:5432/staging_lusan_pos
spring.datasource.username=staging_user
spring.datasource.password=staging_password
spring.jpa.hibernate.ddl-auto=validate

# SIAT service configuration for staging
siat.url-mock=https://staging-siat.impuestos.gob.bo
siat.nit=STAGING_NIT_12345678
siat.razon-social=LUSAN RETAIL S.R.L. [STAGING]
siat.ambiente=2
siat.modalidad=2
siat.codigo-sucursal=0
siat.codigo-punto-vento=0
```

## System Configuration

### Environment Variables
Here are critical environment variables used throughout the system:

| Variable | Description | Default | Notes |
|----------|-------------|---------|-------|
| `DB_USER` | Database username | `pos_user` | Requires secure value in production |
| `DB_PASS` | Database password | `secure_password` | Should use vault secrets in production |
| `JWT_SECRET` | JWT token secret | `abc123` | Must have minimum 256-bit strength |
| `SIAT_TOKEN` | SIAT service token | `TOKEN_SISTEMA_MOCK_12345` | Rotate regularly for security |
| `SIAT_CERT_BASE64` | SIAT certificate in base64 | `empty` | Required for production |
| `SIAT_CERT_PASSWORD` | SIAT certificate password | `changeit` | Should use secure vault |
| `SIAT_CERT_ALIAS` | SIAT certificate alias | `siat` | Should match certificate configuration |

### Configuration Files
The application uses these configuration files:
- `application-dev.properties`: H2 in-memory database for development
- `application-pro.properties`: PostgreSQL configuration for production
- `application.properties`: Base configuration common to all environments

## API Endpoints

### Inventory Management
- GET /api/inventory
- POST /api/inventory

### Invoice Processing
- POST /api/invoice

### Authentication
- POST /api/auth/login

## Dependencies
- Spring Boot 2.7.x
- Spring Data JPA
- Spring Security
- Thymeleaf
- Apache CXF for SOAP integration

## Running with Profiles

You can run the application with different profiles:

```bash
# Development profile
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Production profile
mvn spring-boot:run -Dspring-boot.run.profiles=pro

# Custom profile (e.g., staging)
mvn spring-boot:run -Dspring-boot.run.profiles=staging
```

## Docker Configuration

For Docker deployment, you can use the following configuration:

```dockerfile
FROM openjdk:25-jdk-slim
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 8383
ENTRYPOINT ["java", "-jar", "app.jar"]
```

## Health Checks

The application provides health endpoints:
- `/actuator/health` - Basic health check
- `/actuator/metrics` - Performance metrics
- `/actuator/prometheus` - Prometheus metrics export