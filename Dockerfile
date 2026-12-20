FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/ src/
RUN mvn -B -ntp clean verify \
    org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
    -DincludeScope=runtime -DexcludeGroupIds=org.projectlombok,org.mapstruct

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN mkdir data && chown 10001:10001 data
COPY --from=build /build/target/personal-finance-*.jar /app/app.jar
COPY --from=build /build/target/dependency/ /app/lib/
USER 10001:10001
ENTRYPOINT ["java", "-cp", "app.jar:lib/*", "ru.personal.finance.service.FinanceMainMenu"]
