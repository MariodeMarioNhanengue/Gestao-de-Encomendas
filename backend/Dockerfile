# Construir e correr com a mesma versão de Java (21, LTS). O pom compila para Java 17, que corre bem no 21.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Os testes correm no CI (GitHub Actions); aqui só se constrói o jar.
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
# Não corre como root
RUN useradd --system --uid 10001 --no-create-home app
COPY --from=build /app/target/*.jar app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
EXPOSE 1111
ENTRYPOINT ["java","-jar","app.jar"]
