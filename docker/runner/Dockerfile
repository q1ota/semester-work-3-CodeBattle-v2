FROM eclipse-temurin:17-jdk-alpine

# Непривилегированный пользователь, ничего сломает в системе
RUN adduser -D -u 1000 runner

COPY run.sh /run.sh
RUN chmod +x /run.sh

USER runner
ENTRYPOINT ["/run.sh"]