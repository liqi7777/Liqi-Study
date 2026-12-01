FROM wj971981/jdk:8u202-alpine3.8

VOLUME ["/opt/webserver/images/soms"]
ARG ARTIFACT
COPY ${ARTIFACT} soms-nav-calculate-provider.jar
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "soms-nav-calculate-provider.jar"]
EXPOSE 8591