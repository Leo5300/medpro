# build
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline

COPY src/ src/
RUN ./mvnw -q -DskipTests clean package

# runtime
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system medpro && useradd --system --gid medpro medpro
COPY --from=build /app/target/medpro.jar app.jar
USER medpro

EXPOSE 8080

# memoria pequena do Render + mensagens em portugues + fuso de Sao Paulo
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-Duser.language=pt", "-Duser.country=BR", "-Duser.timezone=America/Sao_Paulo", "-jar", "app.jar"]
