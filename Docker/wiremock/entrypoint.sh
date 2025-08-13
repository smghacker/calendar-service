#!/bin/bash
set -e

KEYSTORE_PATH="/home/wiremock/keystore.jks"
KEYSTORE_PASS="password"
ALIAS="sendgrid-mock"
DNAME="CN=sendgrid-mock"
SAN_EXT="dns:sendgrid-mock"

if [ ! -f "$KEYSTORE_PATH" ]; then
    echo "Generating self-signed certificate for ${SAN_EXT} ..."
    keytool -genkeypair \
      -alias "$ALIAS" \
      -keyalg RSA \
      -keysize 2048 \
      -validity 365 \
      -dname "$DNAME" \
      -ext "SAN=${SAN_EXT}" \
      -keystore "$KEYSTORE_PATH" \
      -storepass "$KEYSTORE_PASS" \
      -keypass "$KEYSTORE_PASS" \
      -noprompt
else
    echo "Keystore already exists at $KEYSTORE_PATH — skipping generation."
fi

echo "Starting WireMock with HTTP and HTTPS..."
exec java \
  -cp "/var/wiremock/lib/*" \
  wiremock.Run \
  --port 8089 \
  --https-port 8443 \
  --https-keystore "$KEYSTORE_PATH" \
  --keystore-password "$KEYSTORE_PASS" \
  --verbose
