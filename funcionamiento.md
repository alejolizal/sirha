# SIRHA – Spring Boot + Vue 3 + Postgres (Dockerized)

Este paquete contiene todo lo necesario para levantar SIRHA con Docker, con base de datos PostgreSQL desde cero, backend en Java Spring Boot y frontend en Vue 3 (Vite).

> Estructura lista para comprimir en `.zip`. Puedes copiar tal cual el árbol y ejecutar `docker compose up -d --build`.

---

## Árbol de proyecto

```
SIRHA/
├─ README.md
├─ docker-compose.yml
├─ .env
├─ Makefile
├─ backend/
│  ├─ Dockerfile
│  ├─ mvnw
│  ├─ mvnw.cmd
│  ├─ .mvn/wrapper/maven-wrapper.jar
│  ├─ .mvn/wrapper/maven-wrapper.properties
│  ├─ pom.xml
│  └─ src/
│     ├─ main/java/com/sirha/
│     │  ├─ SirhaApplication.java
│     │  ├─ config/CorsConfig.java
│     │  ├─ controller/HoursController.java
│     │  ├─ controller/SuggestController.java
│     │  ├─ dto/ParseRequest.java
│     │  ├─ dto/ParseResponse.java
│     │  ├─ dto/SaveEntryRequest.java
│     │  ├─ model/
│     │  │  ├─ ids/AstSistemaId.java
│     │  │  ├─ AstSistema.java
│     │  │  ├─ AstTCatalogoSistema.java
│     │  │  ├─ AstTiposRequerimiento.java
│     │  │  ├─ AstTiposCeleridad.java
│     │  │  ├─ AstUsuarios.java
│     │  │  ├─ AstHorasTrabajo.java
│     │  │  ├─ AstRoles.java
│     │  │  ├─ AstUsuarioRol.java
│     │  │  ├─ AstInstitucion.java
│     │  │  ├─ AstSubdireccion.java
│     │  │  ├─ AstDepartamento.java
│     │  │  └─ AstArea.java
│     │  ├─ repo/
│     │  │  ├─ AstSistemaRepo.java
│     │  │  ├─ AstTCatalogoSistemaRepo.java
│     │  │  ├─ AstTiposRequerimientoRepo.java
│     │  │  ├─ AstTiposCeleridadRepo.java
│     │  │  ├─ AstUsuariosRepo.java
│     │  │  ├─ AstHorasTrabajoRepo.java
│     │  │  ├─ AstAreaRepo.java
│     │  │  └─ AstRolesRepos.java
│     │  └─ service/
│     │     ├─ ParseService.java
│     │     └─ SuggestService.java
│     └─ main/resources/
│        ├─ application.yml
│        └─ banner.txt
├─ db/
│  └─ init/
│     ├─ 01_schema.sql
│     └─ 02_seed.sql
└─ frontend/
   ├─ Dockerfile
   ├─ package.json
   ├─ vite.config.js
   └─ src/
      ├─ main.js
      ├─ App.vue
      ├─ api.js
      └─ components/
         ├─ TextEntry.vue
         └─ FormEntry.vue
```

---

## 1) docker-compose.yml

```yaml
a version: "3.9"
services:
  db:
    image: postgres:16
    container_name: sirha_db
    restart: unless-stopped
    env_file: .env
    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    ports:
      - "5432:5432"
    volumes:
      - sirha-data:/var/lib/postgresql/data
      - ./db/init:/docker-entrypoint-initdb.d

  backend:
    build: ./backend
    container_name: sirha_backend
    restart: unless-stopped
    env_file: .env
    environment:
      SPRING_PROFILES_ACTIVE: docker
      DB_HOST: db
      DB_PORT: 5432
      DB_NAME: ${POSTGRES_DB}
      DB_USER: ${POSTGRES_USER}
      DB_PASS: ${POSTGRES_PASSWORD}
    depends_on:
      - db
    ports:
      - "8080:8080"

  frontend:
    build: ./frontend
    container_name: sirha_frontend
    restart: unless-stopped
    depends_on:
      - backend
    environment:
      VITE_API_BASE: http://localhost:8080
    ports:
      - "5173:80"

volumes:
  sirha-data:
```

> Nota: Frontend se sirve con Nginx en el contenedor.

---

## 2) .env

```env
POSTGRES_DB=sirha
POSTGRES_USER=sirha
POSTGRES_PASSWORD=sirha
```

---

## 3) Makefile (opcional)

```makefile
up:
	docker compose up -d --build

down:
	docker compose down

logs:
	docker compose logs -f --tail=200

zip:
	git ls-files > /dev/null 2>&1 || true
	tar -czf sirha.zip .
	@echo "Generado sirha.zip"
```

---

## 4) DB/init – 01_schema.sql

```sql
-- PostgreSQL schema basado en el modelo entregado
CREATE SCHEMA IF NOT EXISTS public;

-- Catálogos base
CREATE TABLE IF NOT EXISTS AST_TIPOS_REQUERIMIENTO (
  TR_COD VARCHAR(20) PRIMARY KEY,
  TR_DESC VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS AST_TIPOS_CELERIDAD (
  TC_COD VARCHAR(20) PRIMARY KEY,
  TC_DESC VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS AST_TCATALOGO_SISTEMA (
  TCS_COD VARCHAR(20) PRIMARY KEY,
  TCS_DESC VARCHAR(200) NOT NULL
);

-- Jerarquía
CREATE TABLE IF NOT EXISTS AST_INSTITUCION (
  INSTITUCION_ID SERIAL PRIMARY KEY,
  NOMBRE VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS AST_SUBDIRECCION (
  SUBDIRECCION_ID SERIAL PRIMARY KEY,
  INSTITUCION_ID INT REFERENCES AST_INSTITUCION(INSTITUCION_ID) ON DELETE CASCADE,
  NOMBRE VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS AST_DEPARTAMENTO (
  DEPARTAMENTO_ID SERIAL PRIMARY KEY,
  SUBDIRECCION_ID INT REFERENCES AST_SUBDIRECCION(SUBDIRECCION_ID) ON DELETE CASCADE,
  NOMBRE VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS AST_AREA (
  AREA_ID SERIAL PRIMARY KEY,
  DEPARTAMENTO_ID INT REFERENCES AST_DEPARTAMENTO(DEPARTAMENTO_ID) ON DELETE CASCADE,
  NOMBRE VARCHAR(200) NOT NULL
);

-- Sistemas (PK compuesta)
CREATE TABLE IF NOT EXISTS AST_SISTEMA (
  ASTS_FECHA_INICIO_DESARROLLO DATE NOT NULL,
  TCS_COD VARCHAR(20) NOT NULL REFERENCES AST_TCATALOGO_SISTEMA(TCS_COD),
  TR_COD VARCHAR(20) NOT NULL REFERENCES AST_TIPOS_REQUERIMIENTO(TR_COD),
  TC_COD VARCHAR(20) NOT NULL REFERENCES AST_TIPOS_CELERIDAD(TC_COD),
  SISTEMA_NOMBRE VARCHAR(200) NOT NULL,
  AREA_ID INT REFERENCES AST_AREA(AREA_ID),
  PRIMARY KEY (ASTS_FECHA_INICIO_DESARROLLO, TCS_COD, TR_COD, TC_COD)
);

-- Usuarios, Roles y horas
CREATE TABLE IF NOT EXISTS AST_USUARIOS (
  USUARIO_ID SERIAL PRIMARY KEY,
  USERNAME VARCHAR(80) UNIQUE NOT NULL,
  NOMBRE VARCHAR(200) NOT NULL,
  AREA_ID INT REFERENCES AST_AREA(AREA_ID)
);

CREATE TABLE IF NOT EXISTS AST_ROLES (
  ROL_ID SERIAL PRIMARY KEY,
  ROL_NOMBRE VARCHAR(80) UNIQUE NOT NULL
);

CREATE TABLE IF NOT EXISTS AST_USUARIO_ROL (
  USUARIO_ID INT REFERENCES AST_USUARIOS(USUARIO_ID) ON DELETE CASCADE,
  ROL_ID INT REFERENCES AST_ROLES(ROL_ID) ON DELETE CASCADE,
  PRIMARY KEY (USUARIO_ID, ROL_ID)
);

CREATE TABLE IF NOT EXISTS AST_HORAS_TRABAJO (
  HORA_ID SERIAL PRIMARY KEY,
  FECHA DATE NOT NULL,
  HORAS NUMERIC(5,2) NOT NULL CHECK (HORAS > 0),
  SISTEMA_FECHA_INICIO DATE NOT NULL,
  SISTEMA_TCS_COD VARCHAR(20) NOT NULL,
  SISTEMA_TR_COD VARCHAR(20) NOT NULL,
  SISTEMA_TC_COD VARCHAR(20) NOT NULL,
  USUARIO_ID INT NOT NULL REFERENCES AST_USUARIOS(USUARIO_ID),
  ACTIVIDAD TEXT NOT NULL,
  AREA_ID INT REFERENCES AST_AREA(AREA_ID),
  FOREIGN KEY (SISTEMA_FECHA_INICIO, SISTEMA_TCS_COD, SISTEMA_TR_COD, SISTEMA_TC_COD)
    REFERENCES AST_SISTEMA(ASTS_FECHA_INICIO_DESARROLLO, TCS_COD, TR_COD, TC_COD)
);

-- Índices útiles
CREATE INDEX IF NOT EXISTS idx_horas_fecha ON AST_HORAS_TRABAJO(FECHA);
CREATE INDEX IF NOT EXISTS idx_horas_usuario ON AST_HORAS_TRABAJO(USUARIO_ID);
```

### 02_seed.sql
```sql
-- Catálogos
INSERT INTO AST_TIPOS_REQUERIMIENTO(TR_COD, TR_DESC) VALUES
  ('COR', 'Corrección'), ('MEJ', 'Mejora')
ON CONFLICT DO NOTHING;

INSERT INTO AST_TIPOS_CELERIDAD(TC_COD, TC_DESC) VALUES
  ('URG', 'Urgente'), ('ALT', 'Alta'), ('MED', 'Media'), ('BAJ', 'Baja')
ON CONFLICT DO NOTHING;

INSERT INTO AST_TCATALOGO_SISTEMA(TCS_COD, TCS_DESC) VALUES
  ('SICO', 'Sistema de Contabilidad'), ('SIGE', 'Sistema de Gestión')
ON CONFLICT DO NOTHING;

-- Jerarquía mínima
INSERT INTO AST_INSTITUCION(NOMBRE) VALUES ('Institución X') ON CONFLICT DO NOTHING;
INSERT INTO AST_SUBDIRECCION(INSTITUCION_ID, NOMBRE)
SELECT INSTITUCION_ID, 'Subdirección TI' FROM AST_INSTITUCION LIMIT 1
ON CONFLICT DO NOTHING;
INSERT INTO AST_DEPARTAMENTO(SUBDIRECCION_ID, NOMBRE)
SELECT SUBDIRECCION_ID, 'Desarrollo' FROM AST_SUBDIRECCION LIMIT 1
ON CONFLICT DO NOTHING;
INSERT INTO AST_AREA(DEPARTAMENTO_ID, NOMBRE)
SELECT DEPARTAMENTO_ID, 'Informática' FROM AST_DEPARTAMENTO LIMIT 1
ON CONFLICT DO NOTHING;

-- Usuario demo
INSERT INTO AST_USUARIOS(USERNAME, NOMBRE, AREA_ID)
SELECT 'demo', 'Usuario Demo', AREA_ID FROM AST_AREA LIMIT 1
ON CONFLICT DO NOTHING;

-- Rol demo
INSERT INTO AST_ROLES(ROL_NOMBRE) VALUES ('admin') ON CONFLICT DO NOTHING;
INSERT INTO AST_USUARIO_ROL(USUARIO_ID, ROL_ID)
SELECT u.USUARIO_ID, r.ROL_ID FROM AST_USUARIOS u CROSS JOIN AST_ROLES r
WHERE u.USERNAME='demo' AND r.ROL_NOMBRE='admin'
ON CONFLICT DO NOTHING;

-- Sistema demo
INSERT INTO AST_SISTEMA(ASTS_FECHA_INICIO_DESARROLLO, TCS_COD, TR_COD, TC_COD, SISTEMA_NOMBRE, AREA_ID)
SELECT CURRENT_DATE, 'SICO', 'COR', 'URG', 'SICO', (SELECT AREA_ID FROM AST_AREA LIMIT 1)
ON CONFLICT DO NOTHING;
```

---

## 5) Backend

### backend/Dockerfile
```dockerfile
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY pom.xml .
COPY .mvn/ .mvn/
COPY mvnw mvnw
RUN chmod +x mvnw && ./mvnw -q -e -DskipTests dependency:go-offline
COPY src ./src
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/sirha-0.0.1.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
```

### backend/pom.xml
```xml
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
  xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.sirha</groupId>
  <artifactId>sirha</artifactId>
  <version>0.0.1</version>
  <properties>
    <java.version>17</java.version>
    <spring-boot.version>3.3.2</spring-boot.version>
  </properties>
  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-dependencies</artifactId>
        <version>${spring-boot.version}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
      <groupId>org.postgresql</groupId>
      <artifactId>postgresql</artifactId>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>org.projectlombok</groupId>
      <artifactId>lombok</artifactId>
      <optional>true</optional>
    </dependency>
  </dependencies>
  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
        <configuration>
          <mainClass>com.sirha.SirhaApplication</mainClass>
        </configuration>
      </plugin>
    </plugins>
  </build>
</project>
```

### backend/src/main/resources/application.yml
```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:sirha}
    username: ${DB_USER:sirha}
    password: ${DB_PASS:sirha}
  jpa:
    hibernate:
      ddl-auto: validate
    properties:
      hibernate.dialect: org.hibernate.dialect.PostgreSQLDialect
    open-in-view: false
  jackson:
    default-property-inclusion: non_null
server:
  port: 8080

logging:
  level:
    org.hibernate.SQL: warn
    org.springframework: info
```

### backend/src/main/resources/banner.txt
```
S I R H A  ▲  Spring Boot + Postgres
```

### backend/src/main/java/com/sirha/SirhaApplication.java
```java
package com.sirha;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SirhaApplication {
  public static void main(String[] args) {
    SpringApplication.run(SirhaApplication.class, args);
  }
}
```

### backend/src/main/java/com/sirha/config/CorsConfig.java
```java
package com.sirha.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

@Configuration
public class CorsConfig {
  @Bean
  public CorsFilter corsFilter() {
    CorsConfiguration config = new CorsConfiguration();
    config.addAllowedOriginPattern("*");
    config.addAllowedHeader("*");
    config.addAllowedMethod("*");
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return new CorsFilter(source);
  }
}
```

### Modelos (JPA)
> Se incluyen clases esenciales para la demo. Puedes ampliar relaciones según se requiera.

#### ids/AstSistemaId.java
```java
package com.sirha.model.ids;

import java.io.Serializable;
import java.time.LocalDate;
import lombok.*;
import jakarta.persistence.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class AstSistemaId implements Serializable {
  private LocalDate astsFechaInicioDesarrollo;
  private String tcsCod;
  private String trCod;
  private String tcCod;
}
```

#### model/AstSistema.java
```java
package com.sirha.model;

import com.sirha.model.ids.AstSistemaId;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="AST_SISTEMA")
@Data
public class AstSistema {
  @EmbeddedId
  private AstSistemaId id;

  @Column(name="SISTEMA_NOMBRE", nullable=false)
  private String sistemaNombre;

  @Column(name="AREA_ID")
  private Integer areaId;
}
```

#### model/AstTCatalogoSistema.java
```java
package com.sirha.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="AST_TCATALOGO_SISTEMA")
@Data
public class AstTCatalogoSistema {
  @Id @Column(name="TCS_COD")
  private String tcsCod;
  @Column(name="TCS_DESC")
  private String tcsDesc;
}
```

#### model/AstTiposRequerimiento.java
```java
package com.sirha.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="AST_TIPOS_REQUERIMIENTO")
@Data
public class AstTiposRequerimiento {
  @Id @Column(name="TR_COD")
  private String trCod;
  @Column(name="TR_DESC")
  private String trDesc;
}
```

#### model/AstTiposCeleridad.java
```java
package com.sirha.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="AST_TIPOS_CELERIDAD")
@Data
public class AstTiposCeleridad {
  @Id @Column(name="TC_COD")
  private String tcCod;
  @Column(name="TC_DESC")
  private String tcDesc;
}
```

#### model/AstUsuarios.java
```java
package com.sirha.model;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="AST_USUARIOS")
@Data
public class AstUsuarios {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
  @Column(name="USUARIO_ID")
  private Integer usuarioId;

  private String username;
  private String nombre;
  private Integer areaId;
}
```

#### model/AstHorasTrabajo.java
```java
package com.sirha.model;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name="AST_HORAS_TRABAJO")
@Data
public class AstHorasTrabajo {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
  @Column(name="HORA_ID")
  private Integer horaId;

  private LocalDate fecha;
  private Double horas;

  @Column(name="SISTEMA_FECHA_INICIO")
  private LocalDate sistemaFechaInicio;
  @Column(name="SISTEMA_TCS_COD")
  private String sistemaTcsCod;
  @Column(name="SISTEMA_TR_COD")
  private String sistemaTrCod;
  @Column(name="SISTEMA_TC_COD")
  private String sistemaTcCod;

  @Column(name="USUARIO_ID")
  private Integer usuarioId;

  private String actividad;
  @Column(name="AREA_ID")
  private Integer areaId;
}
```

*(Clases para roles/jerarquía incluidas en el árbol, puedes agregarlas de forma similar si las vas a exponer por API.)*

### Repositorios
```java
// AstSistemaRepo.java
package com.sirha.repo;
import com.sirha.model.AstSistema;
import com.sirha.model.ids.AstSistemaId;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AstSistemaRepo extends JpaRepository<AstSistema, AstSistemaId> {}
```

```java
// AstTCatalogoSistemaRepo.java
package com.sirha.repo;
import com.sirha.model.AstTCatalogoSistema;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AstTCatalogoSistemaRepo extends JpaRepository<AstTCatalogoSistema, String> {}
```

```java
// AstTiposRequerimientoRepo.java
package com.sirha.repo;
import com.sirha.model.AstTiposRequerimiento;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AstTiposRequerimientoRepo extends JpaRepository<AstTiposRequerimiento, String> {}
```

```java
// AstTiposCeleridadRepo.java
package com.sirha.repo;
import com.sirha.model.AstTiposCeleridad;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AstTiposCeleridadRepo extends JpaRepository<AstTiposCeleridad, String> {}
```

```java
// AstUsuariosRepo.java
package com.sirha.repo;
import com.sirha.model.AstUsuarios;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AstUsuariosRepo extends JpaRepository<AstUsuarios, Integer> {
  AstUsuarios findByUsername(String username);
}
```

```java
// AstHorasTrabajoRepo.java
package com.sirha.repo;
import com.sirha.model.AstHorasTrabajo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
public interface AstHorasTrabajoRepo extends JpaRepository<AstHorasTrabajo, Integer> {
  List<AstHorasTrabajo> findByUsuarioIdAndFechaBetween(Integer usuarioId, LocalDate from, LocalDate to);
}
```

### DTOs
```java
// ParseRequest.java
package com.sirha.dto;
import lombok.*;

@Data
public class ParseRequest {
  private String texto; // entrada única de texto
  private String usuario; // username
}
```

```java
// ParseResponse.java
package com.sirha.dto;
import lombok.*;
import java.util.*;

@Data
@Builder
public class ParseResponse {
  private Map<String,Object> entendido;
  private Map<String, List<String>> candidatos;
  private List<String> faltantes;
  private List<String> sugerencias_inline;
  private String accion; // confirmar|preguntar|corregir
}
```

```java
// SaveEntryRequest.java
package com.sirha.dto;
import lombok.*;
import java.time.LocalDate;

@Data
public class SaveEntryRequest {
  private LocalDate fecha;
  private Double horas;
  private String sistema;
  private String tipoRequerimiento;
  private String celeridad;
  private String area;
  private String actividad;
  private String usuario; // username
}
```

### Services

```java
// ParseService.java
package com.sirha.service;

import com.sirha.dto.ParseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

@Service
@RequiredArgsConstructor
public class ParseService {
  private static final Pattern HORAS = Pattern.compile("(\\d{1,2}(?:[.,]\\d)?)\\s*(?:h|hora|horas)\\b", Pattern.CASE_INSENSITIVE);
  private static final Pattern FECHA1 = Pattern.compile("(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})");

  public ParseResponse parse(String texto) {
    if (texto == null) texto = "";
    String t = texto.trim();
    Map<String,Object> ent = new LinkedHashMap<>();
    List<String> falt = new ArrayList<>();

    // Fecha: hoy/ayer o dd/MM/yyyy
    LocalDate hoy = LocalDate.now();
    if (t.toLowerCase().contains("hoy")) ent.put("fecha", hoy.toString());
    else if (t.toLowerCase().contains("ayer")) ent.put("fecha", hoy.minusDays(1).toString());
    else {
      Matcher m = FECHA1.matcher(t);
      if (m.find()) {
        int d = Integer.parseInt(m.group(1));
        int M = Integer.parseInt(m.group(2));
        int y = Integer.parseInt(m.group(3));
        if (y < 100) y += 2000;
        ent.put("fecha", LocalDate.of(y, M, d).toString());
      }
    }

    // Horas
    Matcher mh = HORAS.matcher(t);
    if (mh.find()) {
      String raw = mh.group(1).replace(',', '.');
      ent.put("horas", Double.parseDouble(raw));
    }

    // Sistema (heurística: primera palabra mayúscula tipo SICO/SIGE)
    String sistema = findToken(t, Arrays.asList("SICO","SIGE"));
    if (sistema != null) ent.put("sistema", sistema);

    // Tipo requerimiento y celeridad (sinónimos)
    Map<String,String> tipos = Map.of(
      "correccion","Corrección","corrección","Corrección","fix","Corrección",
      "mejora","Mejora","feature","Mejora","mantencion","Mantenimiento","mantenimiento","Mantenimiento"
    );
    tipos.keySet().forEach(k -> { if (t.toLowerCase().contains(k)) ent.put("tipoRequerimiento", tipos.get(k)); });

    Map<String,String> cel = Map.of("urgente","Urgente","alta","Alta","media","Media","baja","Baja");
    cel.keySet().forEach(k -> { if (t.toLowerCase().contains(k)) ent.put("celeridad", cel.get(k)); });

    // Área (palabras comunes)
    String area = findToken(t, Arrays.asList("Informática","Operaciones","Desarrollo"));
    if (area != null) ent.put("area", area);

    // Actividad: después de "Descripción:" o último segmento tras coma
    String actividad = null;
    int i = t.toLowerCase().indexOf("descripción:");
    if (i >= 0) actividad = t.substring(i+12).trim();
    else if (t.contains(",")) actividad = t.substring(t.lastIndexOf(',')+1).trim();
    if (actividad != null && !actividad.isEmpty()) ent.put("actividad", actividad);

    // Candidatos para autocompletar
    Map<String, List<String>> cand = new LinkedHashMap<>();
    cand.put("sistemas", Arrays.asList("SICO","SIGE"));
    cand.put("tipos", Arrays.asList("Corrección","Mejora","Mantenimiento"));
    cand.put("areas", Arrays.asList("Informática","Operaciones","Desarrollo"));

    // Faltantes
    for (String req: List.of("fecha","horas","sistema","tipoRequerimiento","celeridad","area","actividad"))
      if (!ent.containsKey(req)) falt.add(req);

    List<String> inline = new ArrayList<>();
    inline.add("Tras 'SICO' escribe: horas: ");
    inline.add("Luego añade: Descripción: …");

    String accion = falt.isEmpty()? "confirmar" : "preguntar";

    return ParseResponse.builder()
      .entendido(ent)
      .candidatos(cand)
      .faltantes(falt)
      .sugerencias_inline(inline)
      .accion(accion)
      .build();
  }

  private String findToken(String text, List<String> tokens) {
    for (String tk : tokens) {
      Pattern p = Pattern.compile("\\b"+Pattern.quote(tk)+"\\b", Pattern.CASE_INSENSITIVE);
      Matcher m = p.matcher(text);
      if (m.find()) return tk;
    }
    return null;
  }
}
```

```java
// SuggestService.java
package com.sirha.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SuggestService {
  public Map<String,List<String>> base() {
    Map<String,List<String>> m = new LinkedHashMap<>();
    m.put("sistemas", Arrays.asList("SICO","SIGE"));
    m.put("tipos", Arrays.asList("Corrección","Mejora","Mantenimiento"));
    m.put("areas", Arrays.asList("Informática","Operaciones","Desarrollo"));
    m.put("celeridades", Arrays.asList("Urgente","Alta","Media","Baja"));
    return m;
  }
}
```

### Controladores
```java
// SuggestController.java
package com.sirha.controller;

import com.sirha.service.SuggestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/suggest")
@RequiredArgsConstructor
public class SuggestController {
  private final SuggestService suggestService;
  @GetMapping
  public Map<String, List<String>> get() { return suggestService.base(); }
}
```

```java
// HoursController.java
package com.sirha.controller;

import com.sirha.dto.ParseRequest;
import com.sirha.dto.ParseResponse;
import com.sirha.dto.SaveEntryRequest;
import com.sirha.model.AstHorasTrabajo;
import com.sirha.model.AstUsuarios;
import com.sirha.repo.AstHorasTrabajoRepo;
import com.sirha.repo.AstUsuariosRepo;
import com.sirha.service.ParseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class HoursController {
  private final ParseService parseService;
  private final AstHorasTrabajoRepo horasRepo;
  private final AstUsuariosRepo usuariosRepo;

  @PostMapping("/parse")
  public ParseResponse parse(@RequestBody ParseRequest req) {
    return parseService.parse(req.getTexto());
  }

  @PostMapping("/entries")
  public ResponseEntity<?> save(@RequestBody SaveEntryRequest r) {
    AstUsuarios u = usuariosRepo.findByUsername(r.getUsuario());
    if (u == null) return ResponseEntity.badRequest().body("Usuario no encontrado");

    AstHorasTrabajo h = new AstHorasTrabajo();
    h.setFecha(r.getFecha());
    h.setHoras(r.getHoras());
    h.setSistemaFechaInicio(LocalDate.now()); // simplificado para demo
    h.setSistemaTcsCod(r.getSistema()); // aquí se asume 'sistema' = TCS_COD del demo (SICO/SIGE)
    h.setSistemaTrCod(mapTipo(r.getTipoRequerimiento()));
    h.setSistemaTcCod(mapCel(r.getCeleridad()));
    h.setUsuarioId(u.getUsuarioId());
    h.setActividad(r.getActividad());
    h.setAreaId(u.getAreaId());

    horasRepo.save(h);
    return ResponseEntity.ok().build();
  }

  private String mapTipo(String s){
    if (s==null) return "MEJ";
    s = s.toLowerCase();
    if (s.contains("corre")) return "COR";
    if (s.contains("mej")) return "MEJ";
    return "MEJ";
  }
  private String mapCel(String s){
    if (s==null) return "MED";
    s = s.toLowerCase();
    if (s.contains("urg")) return "URG";
    if (s.contains("alt")) return "ALT";
    if (s.contains("baj")) return "BAJ";
    return "MED";
  }
}
```

> **Nota:** Para un mapeo exacto de sistemas contra la PK compuesta de `AST_SISTEMA`, ajusta `save()` para buscar por `AstSistemaId` real (fecha inicio + TCS/TR/TC). Aquí se deja simplificado para la demo.

---

## 6) Frontend (Vue 3 + Vite)

### frontend/Dockerfile
```dockerfile
# build
FROM node:20 AS build
WORKDIR /app
COPY package.json package-lock.json* ./
RUN npm ci
COPY . .
RUN npm run build

# serve
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
```

### frontend/package.json
```json
{
  "name": "sirha-ui",
  "private": true,
  "version": "0.0.1",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "axios": "^1.7.2",
    "vue": "^3.4.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.0.0",
    "vite": "^5.0.0"
  }
}
```

### frontend/vite.config.js
```js
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: process.env.VITE_API_BASE || 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
```

### frontend/src/main.js
```js
import { createApp } from 'vue'
import App from './App.vue'
createApp(App).mount('#app')
```

### frontend/src/api.js
```js
import axios from 'axios'
const api = axios.create({ baseURL: '/api' })
export const getSuggest = () => api.get('/suggest').then(r=>r.data)
export const parseText = (texto, usuario) => api.post('/parse', { texto, usuario }).then(r=>r.data)
export const saveEntry = (payload) => api.post('/entries', payload).then(r=>r.data)
```

### frontend/src/App.vue
```vue
<template>
  <main style="max-width:900px;margin:40px auto;padding:20px">
    <h1>SIRHA</h1>
    <p>Entrada única con autocompletado o formulario clásico.</p>

    <section style="display:grid;grid-template-columns:1fr 1fr;gap:16px">
      <TextEntry @confirm="onConfirm" />
      <FormEntry @confirm="onConfirm" />
    </section>

    <div v-if="toast" style="margin-top:16px;padding:12px;border:1px solid #ccc">{{ toast }}</div>
  </main>
</template>

<script setup>
import { ref } from 'vue'
import TextEntry from './components/TextEntry.vue'
import FormEntry from './components/FormEntry.vue'

const toast = ref('')
function onConfirm(){
  toast.value = 'Guardado OK'
  setTimeout(()=> toast.value='', 3000)
}
</script>
```

### frontend/src/components/TextEntry.vue
```vue
<template>
  <div style="border:1px solid #ddd;border-radius:8px;padding:12px">
    <h3>Entrada única</h3>
    <textarea v-model="texto" rows="6" placeholder="Ej: hoy SICO 3.5h, corrección urgente, Descripción: Validación de usuarios">
    </textarea>
    <div style="margin-top:8px;display:flex;gap:8px">
      <button @click="doParse">Interpretar</button>
      <button :disabled="!canConfirm" @click="confirmar">Confirmar</button>
    </div>

    <pre v-if="resp" style="background:#fafafa;border:1px dashed #ccc;padding:8px;white-space:pre-wrap">{{ pretty(resp) }}</pre>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { parseText, saveEntry } from '../api'

const texto = ref('')
const resp = ref(null)
const usuario = 'demo'

const canConfirm = computed(()=> resp.value && resp.value.accion === 'confirmar')

function pretty(o){ return JSON.stringify(o, null, 2) }

async function doParse(){
  resp.value = await parseText(texto.value, usuario)
}

async function confirmar(){
  const e = resp.value?.entendido || {}
  await saveEntry({
    fecha: e.fecha,
    horas: e.horas,
    sistema: e.sistema || 'SICO',
    tipoRequerimiento: e.tipoRequerimiento,
    celeridad: e.celeridad,
    area: e.area,
    actividad: e.actividad,
    usuario
  })
  resp.value = null
  texto.value = ''
  emit('confirm')
}
</script>
```

### frontend/src/components/FormEntry.vue
```vue
<template>
  <div style="border:1px solid #ddd;border-radius:8px;padding:12px">
    <h3>Formulario clásico</h3>
    <form @submit.prevent="submit">
      <label>Fecha <input type="date" v-model="f.fecha"></label>
      <label>Horas <input type="number" step="0.1" v-model.number="f.horas"></label>
      <label>Sistema
        <select v-model="f.sistema">
          <option v-for="s in sug.sistemas" :key="s" :value="s">{{ s }}</option>
        </select>
      </label>
      <label>Tipo
        <select v-model="f.tipoRequerimiento">
          <option v-for="t in sug.tipos" :key="t" :value="t">{{ t }}</option>
        </select>
      </label>
      <label>Celeridad
        <select v-model="f.celeridad">
          <option>Urgente</option><option>Alta</option><option>Media</option><option>Baja</option>
        </select>
      </label>
      <label>Área
        <select v-model="f.area">
          <option v-for="a in sug.areas" :key="a" :value="a">{{ a }}</option>
        </select>
      </label>
      <label>Actividad
        <input v-model="f.actividad" placeholder="Descripción breve" />
      </label>
      <button type="submit">Guardar</button>
    </form>
  </div>
</template>

<script setup>
import { reactive, onMounted } from 'vue'
import { getSuggest, saveEntry } from '../api'

const f = reactive({ fecha: new Date().toISOString().slice(0,10), horas: 1, sistema: 'SICO', tipoRequerimiento: 'Corrección', celeridad: 'Media', area: 'Informática', actividad: '' })
const sug = reactive({ sistemas: [], tipos: [], areas: [] })
const usuario = 'demo'

onMounted(async()=>{
  const s = await getSuggest(); Object.assign(sug, s)
})

async function submit(){
  await saveEntry({ ...f, usuario })
  emit('confirm')
}
</script>
```

---

## 7) README.md (uso rápido)

```md
# SIRHA (Docker)

## Requisitos
- Docker y Docker Compose

## Levantar
```bash
docker compose up -d --build
```

- Frontend: http://localhost:5173
- Backend:  http://localhost:8080
- Postgres: puerto 5432 (usuario/clave: sirha/sirha)

## Probar parsing
```bash
curl -X POST http://localhost:8080/api/parse -H 'Content-Type: application/json' \
  -d '{"texto":"hoy SICO 3.5h, corrección urgente, Descripción: Validación de usuarios","usuario":"demo"}'
```

## Guardar una entrada
```bash
curl -X POST http://localhost:8080/api/entries -H 'Content-Type: application/json' \
  -d '{"fecha":"2025-09-16","horas":3.5,"sistema":"SICO","tipoRequerimiento":"Corrección","celeridad":"Urgente","area":"Informática","actividad":"Validación de usuarios","usuario":"demo"}'
```

## Notas
- El esquema respeta tablas base y extensiones. La PK compuesta de `AST_SISTEMA` está modelada con `@Embeddable`.
- Para producción, reemplaza los valores simplificados en `HoursController.save()` para resolver exactamente el `AstSistemaId`.
- Semillas mínimas incluidas en `db/init/02_seed.sql`.
```

---

## 8) Tips de personalización rápida
- Agrega más sistemas/catálogos en `02_seed.sql`.
- Amplía `ParseService` con más sinónimos y abreviaturas.
- Añade autenticación (Spring Security + JWT) si lo necesitas.

---

## 9) Licencia
MIT

