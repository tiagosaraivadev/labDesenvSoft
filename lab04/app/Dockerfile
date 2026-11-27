# Imagem de produção (Render). Build em duas etapas: compila com Maven e roda só com o JRE.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src src
# maven.test.skip: não compila nem baixa dependências de teste (os testes rodam fora da imagem)
RUN ./mvnw -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home moeda
COPY --from=build /build/target/moeda-estudantil-*.jar app.jar
USER moeda
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
# Plano gratuito do Render tem 512 MB: limita o heap e usa o coletor mais leve.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=65", "-XX:+UseSerialGC", "-Xss512k", "-jar", "app.jar"]
