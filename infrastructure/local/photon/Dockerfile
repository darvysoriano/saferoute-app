# Photon (Apache 2.0) construido desde el JAR oficial (SDD §11, §15.2).
FROM eclipse-temurin:25.0.5_8-jre
ARG PHOTON_VERSION=1.3.0
WORKDIR /photon
ADD https://github.com/komoot/photon/releases/download/${PHOTON_VERSION}/photon-${PHOTON_VERSION}.jar /photon/photon.jar
EXPOSE 2322
ENTRYPOINT ["java", "-jar", "/photon/photon.jar", "-listen-ip", "0.0.0.0"]
