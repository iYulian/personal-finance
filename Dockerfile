FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src/ src/
RUN mvn -B -ntp clean verify \
    org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
    -DincludeScope=runtime -DexcludeGroupIds=org.projectlombok

FROM hashicorp/http-echo:1.0.0@sha256:fcb75f691c8b0414d670ae570240cbf95502cc18a9ba57e982ecac589760a186 AS http

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN mkdir data && chown 10001:10001 data
COPY --from=build /build/target/personal-finance-*.jar /app/app.jar
COPY --from=build /build/target/dependency/ /app/lib/
COPY --from=http /http-echo /usr/local/bin/http-echo
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["/bin/sh", "-ec", "http-echo -listen=:8080 -text=OK </dev/null >&2 & exec \"$@\"", "entrypoint"]
CMD ["java", "-cp", "app.jar:lib/*", "ru.personal.finance.service.FinanceMainMenu"]
