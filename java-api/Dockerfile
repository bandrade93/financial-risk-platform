# =========================
# STAGE 1 - BUILD
# =========================
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app

# Copia apenas arquivos necessários para baixar dependências
COPY pom.xml .
RUN mvn dependency:go-offline

# Copia o resto do projeto
COPY src ./src

# Compila o projeto
RUN mvn clean package -DskipTests

# =========================
# STAGE 2 - RUNTIME
# =========================
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copia apenas o JAR gerado
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java","-jar","app.jar"]
