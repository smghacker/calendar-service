#!/bin/bash
set -e

WIREMOCK_HOST="sendgrid-mock"
WIREMOCK_PORT=8443
TRUSTSTORE_PASS="changeit"
ALIAS="wiremockCA"

echo "Waiting for WireMock to generate its certificate..."
for i in {1..30}; do
  if echo | openssl s_client -connect ${WIREMOCK_HOST}:${WIREMOCK_PORT} -servername ${WIREMOCK_HOST} 2>/dev/null | grep -q "BEGIN CERTIFICATE"; then
    break
  fi
  sleep 1
done

echo "Fetching WireMock's TLS certificate..."
openssl s_client -showcerts -servername ${WIREMOCK_HOST} -connect ${WIREMOCK_HOST}:${WIREMOCK_PORT} < /dev/null 2>/dev/null \
    | sed -ne '/-BEGIN CERTIFICATE-/,/-END CERTIFICATE-/p' > /tmp/wiremock-cert.pem

KEYTOOL=$(which keytool)

# Find truststore path in common locations
for path in \
  "${JAVA_HOME}/lib/security/cacerts" \
  "${JAVA_HOME}/conf/security/cacerts" \
  "/etc/ssl/certs/java/cacerts" \
  "/opt/java/openjdk/lib/security/cacerts" \
  "/opt/java/openjdk/conf/security/cacerts"
do
  if [ -f "$path" ]; then
    truststore="$path"
    break
  fi
done

if [ -z "$truststore" ]; then
  echo "ERROR: Could not find cacerts truststore file in known locations."
  exit 1
fi

echo "Using truststore at: $truststore"

echo "Deleting old WireMock cert from truststore (if exists)..."
${KEYTOOL} -delete -alias "$ALIAS" -keystore "$truststore" -storepass "$TRUSTSTORE_PASS" || true

echo "Importing WireMock certificate into JVM truststore..."
${KEYTOOL} -importcert -noprompt -trustcacerts -alias "$ALIAS" \
    -file /tmp/wiremock-cert.pem -keystore "$truststore" -storepass "$TRUSTSTORE_PASS"

echo "Starting Spring Boot application..."
exec java ${JAVA_OPTS} -jar /app/app.jar "$@"
