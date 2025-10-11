# ---- Base image (JDK for building & running) ----
FROM eclipse-temurin:17-jdk-alpine AS base

# ---- Builder stage ----
FROM base AS builder
WORKDIR /opt/app
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
# Fix: Make mvnw executable
RUN chmod +x ./mvnw
RUN ./mvnw -q -B dependency:go-offline
COPY src ./src
RUN ./mvnw -q -B clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine AS runner
WORKDIR /opt/app
EXPOSE 8080
COPY --from=builder /opt/app/target/*.jar /opt/app/app.jar
ENTRYPOINT ["java","-jar","/opt/app/app.jar"]
