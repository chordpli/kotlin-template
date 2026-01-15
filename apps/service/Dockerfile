FROM eclipse-temurin:24-jre-alpine
VOLUME /tmp
ARG JAR_FILE=apps/service/build/libs/*.jar
COPY ${JAR_FILE} app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
