FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY HospitalApp.java .
RUN javac HospitalApp.java

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/*.class ./
# Vercel sends traffic to port 80
ENV PORT=80
EXPOSE 80
CMD ["java", "HospitalApp"]
