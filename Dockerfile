FROM europe-north1-docker.pkg.dev/cgr-nav/pull-through/nav.no/jre@sha256:8c029d476273720ed6989bc18943073951ef6508c68f5844883a3cb26a0512d0
ENV TZ="Europe/Oslo"
COPY target/oebs-mainmanager-api-*.jar app.jar
CMD ["-jar","app.jar"]