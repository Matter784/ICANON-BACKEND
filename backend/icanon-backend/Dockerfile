# build
FROM maven:3.9.14-eclipse-temurin-21 AS build

WORKDIR /app

# load dependecies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# clean & build
COPY src ./src

RUN mvn clean package -DskipTests

# run .jar file
FROM eclipse-temurin:21-jre-jammy

# install testing capabilities
RUN apt-get update && apt-get install -y default-mysql-client curl

WORKDIR /app

COPY --from=build /app/target/*.jar icanon-backend.jar

EXPOSE 8080

# keep the JVM inside the container memory limit (important on small Render instances)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar icanon-backend.jar"]
