FROM wiremock/wiremock:3.3.1
USER root
# Copy stub mappings into WireMock's default mappings directory
COPY mappings /home/wiremock/mappings
COPY entrypoint.sh /usr/local/bin/wiremock-entrypoint.sh
RUN chmod +x /usr/local/bin/wiremock-entrypoint.sh
ENTRYPOINT ["/usr/local/bin/wiremock-entrypoint.sh"]
