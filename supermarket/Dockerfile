# ---- build stage: compile the Java code ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src ./src
RUN mkdir out \
 && javac -d out $(find src -name "*.java") \
 && printf "Main-Class: com.supermarket.server.ApiServer\n" > manifest.txt \
 && jar cfm supermarket.jar manifest.txt -C out .

# ---- run stage: small runtime image ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/supermarket.jar .
COPY web ./web
ENV PORT=8080
ENV DATA_FILE=/data/store.dat
VOLUME /data
EXPOSE 8080
CMD ["java", "-jar", "supermarket.jar"]
