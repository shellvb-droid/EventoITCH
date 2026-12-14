# imagen de EventoITCH
# se arma en dos etapas: en la primera se compila con maven y en la segunda solo se copia el .jar,
# asi la imagen final no lleva el codigo fuente ni maven, solo java y la aplicacion

# etapa 1: compilar (java 21, el mismo que pide el pom.xml)
FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /proyecto

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# si mvnw se guardo en windows trae saltos de linea \r\n y linux no lo puede ejecutar; aqui se le quitan
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY src/ src/
# el cache de /root/.m2 hace que las dependencias no se descarguen otra vez en cada compilacion
# las pruebas se saltan porque necesitan la base de datos y aqui todavia no existe
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -DskipTests package

# etapa 2: imagen que se ejecuta (solo el jre, es mas ligera)
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=compilacion /proyecto/target/*.jar app.jar

# carpetas para las fotos y las constancias en pdf (en docker-compose se guardan en un volumen)
RUN mkdir -p /app/archivos/imagenes /app/archivos/pdf

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
