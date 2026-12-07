# Semana 17 - imagen del backend Spring Boot (Java 25), en dos etapas.

# ETAPA 1: compilar con el Maven Wrapper del proyecto sobre el JDK 25.
FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# Primero solo lo necesario para descargar dependencias: si no cambia el pom,
# Docker reutiliza esta capa y las siguientes compilaciones son mucho mas rapidas.
COPY mvnw pom.xml ./
COPY .mvn .mvn
# Un clon en Windows puede dejar mvnw con fin de linea CRLF; Linux no lo ejecuta asi.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src ./src
# Las pruebas se ejecutan antes, con ".\mvnw.cmd verify"; aqui solo se empaqueta.
RUN ./mvnw -B -q -DskipTests package

# ETAPA 2: ejecutar solo con el JRE 25, sin Maven ni codigo fuente.
FROM eclipse-temurin:25-jre
WORKDIR /app

# Usuario sin privilegios. La carpeta uploads guarda los archivos clinicos y se
# monta como volumen en compose.yaml para que sobreviva a un nuevo contenedor.
RUN groupadd --system app && useradd --system --gid app app \
    && mkdir -p /app/uploads && chown app:app /app/uploads

COPY --from=build --chown=app:app /workspace/target/*.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
