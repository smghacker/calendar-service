#!/bin/bash
set -e

WIREMOCK_HOST="sendgrid-mock"
WIREMOCK_PORT=8443

echo "Waiting for WireMock to generate its certificate..."
# Wait until the WireMock HTTPS port is reachable and returns a certificate
for i in {1..30}; do
  if echo | openssl s_client -connect ${WIREMOCK_HOST}:${WIREMOCK_PORT} -servername ${WIREMOCK_HOST} 2>/dev/null | grep -q "BEGIN CERTIFICATE"; then
    break
  fi
  sleep 1
done

echo "Fetching WireMock's TLS certificate..."
openssl s_client -showcerts -servername ${WIREMOCK_HOST} -connect ${WIREMOCK_HOST}:${WIREMOCK_PORT} < /dev/null 2>/dev/null \
    | sed -ne '/-BEGIN CERTIFICATE-/,/-END CERTIFICATE-/p' > /tmp/wiremock-cert.pem
# The above openssl command connects to WireMock and extracts the PEM-formatted server certificate:contentReference[oaicite:9]{index=9}.

echo "Importing WireMock certificate into JVM truststore..."
KEYTOOL=$(which keytool)
# Use the default cacerts location for OpenJDK (JAVA_HOME/lib/security/cacerts):contentReference[oaicite:10]{index=10}:
truststore="$(${JAVA_HOME:+$JAVA_HOME/}bin/java -XshowSettings:properties -version 2>&1 | grep 'java.home' | awk '{print $3}')/lib/security/cacerts"
# (The above finds java.home and appends /lib/security/cacerts)
# If JAVA_HOME is set, we could also use $JAVA_HOME/lib/security/cacerts directly.

${KEYTOOL} -importcert -noprompt -trustcacerts -alias wiremockCA \
    -file /tmp/wiremock-cert.pem -keystore "$truststore" -storepass changeit

echo "Starting Spring Boot application..."
exec java ${JAVA_OPTS} -jar /app/app.jar "$@"