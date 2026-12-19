FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw mvnw
RUN chmod +x mvnw
COPY src src
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:25-jre
RUN useradd --create-home --shell /usr/sbin/nologin foodbridge
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
USER foodbridge
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
