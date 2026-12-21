FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY . .
RUN sh ./mvnw -q -B -pl info-service -am package -DskipTests

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
COPY --from=build /app/info-service/target/info-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
