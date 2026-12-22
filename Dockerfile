# Étape 1 : compilation Java 21
FROM eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /app

COPY src ./src
COPY lib ./lib

RUN mkdir -p classes && \
    find src -name "*.java" > sources.txt && \
    javac -encoding UTF-8 -d classes -cp "lib/*" @sources.txt

# Étape 2 : image d'exécution (JRE 21 glibc compatible SQLite JDBC)
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

COPY --from=builder /app/classes ./classes
COPY lib ./lib

ENV PORT=8080
ENV VOYACI_DATA_DIR=/app/donnees

RUN mkdir -p /app/donnees

EXPOSE 8080

CMD ["sh", "-c", "java -cp 'classes:lib/*' ci.esatic.agence.serveur.PasserelleHttp ${PORT:-8080}"]
