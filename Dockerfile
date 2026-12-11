FROM europe-north1-docker.pkg.dev/cgr-nav/pull-through/nav.no/jre@sha256:420fcb8765747147c55770dcb1b752feca14fae3f42e8527b278dfee000adc94
ENV TZ="Europe/Oslo"
COPY target/oebs-mainmanager-api-*.jar app.jar
CMD ["-jar","app.jar"]