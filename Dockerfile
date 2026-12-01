FROM eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /opt/app

ENV MAVEN_OPTS="-Xmx384m -XX:+UseSerialGC"

COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B
COPY ./src ./src
RUN ./mvnw clean package -DskipTests -B

FROM eclipse-temurin:21-jre-jammy
WORKDIR /opt/app

EXPOSE 8080

# Cap JVM heap and non-heap memory to stay safely within Render's 512 MB free tier limit
ENV JAVA_OPTS="-Xms128m -Xmx256m -XX:+UseSerialGC -XX:ReservedCodeCacheSize=64m -XX:MaxDirectMemorySize=64m -Xss512k -XX:+ExitOnOutOfMemoryError"

COPY --from=builder /opt/app/target/*.jar app.jar

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar app.jar"]
