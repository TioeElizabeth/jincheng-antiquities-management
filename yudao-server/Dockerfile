FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml ./
COPY yudao-dependencies/ yudao-dependencies/
COPY yudao-framework/ yudao-framework/
COPY yudao-module-system/ yudao-module-system/
COPY yudao-module-heritage/ yudao-module-heritage/
COPY yudao-server/ yudao-server/
RUN mvn -B -pl yudao-server -am clean verify

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/yudao-server/target/yudao-server-*.jar /app/server.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/server.jar"]
