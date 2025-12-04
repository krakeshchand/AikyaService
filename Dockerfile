FROM eclipse-temurin:17-jdk

ADD target/identity-server.jar identity-server.jar

ENTRYPOINT ["java","-jar","/identity-server.jar"]