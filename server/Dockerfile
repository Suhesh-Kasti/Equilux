# syntax=docker/dockerfile:1

# ---- fetch and verify the PocketBase release ----
FROM alpine:3.20 AS fetch
ARG PB_VERSION
ARG TARGETARCH
RUN test -n "${PB_VERSION}" || (echo "PB_VERSION build arg is required" && exit 1)
RUN apk add --no-cache ca-certificates curl unzip
WORKDIR /tmp
RUN set -eux; \
    case "${TARGETARCH:-arm64}" in \
      arm64) PB_ARCH=arm64 ;; \
      amd64) PB_ARCH=amd64 ;; \
      *) echo "unsupported arch ${TARGETARCH}"; exit 1 ;; \
    esac; \
    BASE="https://github.com/pocketbase/pocketbase/releases/download/v${PB_VERSION}"; \
    ZIP="pocketbase_${PB_VERSION}_linux_${PB_ARCH}.zip"; \
    curl -fsSLO "${BASE}/${ZIP}"; \
    curl -fsSLO "${BASE}/checksums.txt"; \
    grep " ${ZIP}\$" checksums.txt | sha256sum -c -; \
    unzip -q "${ZIP}" pocketbase; \
    chmod +x pocketbase

# ---- runtime ----
FROM alpine:3.20
RUN apk add --no-cache ca-certificates tzdata wget \
 && addgroup -S -g 10001 pb \
 && adduser -S -u 10001 -G pb pb \
 && mkdir -p /pb/pb_data /pb/pb_migrations /pb/pb_hooks \
 && chown -R pb:pb /pb
COPY --from=fetch /tmp/pocketbase /pb/pocketbase
COPY --chown=pb:pb pb_migrations /pb/pb_migrations
COPY --chown=pb:pb pb_hooks /pb/pb_hooks
USER pb
WORKDIR /pb
EXPOSE 8090
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8090/api/health >/dev/null || exit 1
ENTRYPOINT ["/pb/pocketbase"]
CMD ["serve", "--http=0.0.0.0:8090", "--dir=/pb/pb_data", "--migrationsDir=/pb/pb_migrations", "--hooksDir=/pb/pb_hooks", "--encryptionEnv=PB_ENCRYPTION_KEY"]
