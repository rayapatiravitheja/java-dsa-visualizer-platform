FROM eclipse-temurin:21-jdk-alpine
RUN addgroup -g 10001 -S sandbox \
    && adduser -u 10001 -S sandbox -G sandbox \
    && mkdir -p /work \
    && chown 10001:10001 /work
WORKDIR /work
USER 10001:10001
