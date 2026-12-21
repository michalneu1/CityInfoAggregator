FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY . .
RUN sh ./mvnw -q -B -pl city-service -am package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
COPY --from=build /app/city-service/target/city-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
