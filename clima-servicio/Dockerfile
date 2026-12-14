# imagen del microservicio de clima
# igual que EventoITCH: primero se compila y luego solo se copia el .jar

# etapa 1: compilar (java 25, el que pide el pom.xml de este proyecto)
FROM eclipse-temurin:25-jdk AS compilacion
WORKDIR /proyecto

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests package

# etapa 2: imagen que se ejecuta
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=compilacion /proyecto/target/*.jar app.jar

EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
