FROM gradle:8.14-jdk21

ARG K6_VERSION=v0.56.0
ARG NODE_MAJOR=22

ENV DEBIAN_FRONTEND=noninteractive \
    GRADLE_USER_HOME=/home/dev/.gradle \
    LANG=C.UTF-8

# Core CLI tools, Postgres/Redis clients, and prerequisites
RUN apt-get update && apt-get install -y --no-install-recommends \
    bash \
    ca-certificates \
    curl \
    git \
    gnupg \
    jq \
    make \
    postgresql-client \
    redis-tools \
    sudo \
    unzip \
    wget \
    && rm -rf /var/lib/apt/lists/*

# Node.js LTS (for bonus Web client React + Vite)
RUN curl -fsSL "https://deb.nodesource.com/setup_${NODE_MAJOR}.x" | bash - \
    && apt-get install -y --no-install-recommends nodejs \
    && rm -rf /var/lib/apt/lists/*

# k6 load testing CLI (supports amd64 and arm64)
RUN ARCH="$(dpkg --print-architecture)" \
    && curl -fsSL "https://github.com/grafana/k6/releases/download/${K6_VERSION}/k6-${K6_VERSION}-linux-${ARCH}.tar.gz" \
        -o /tmp/k6.tar.gz \
    && tar -xzf /tmp/k6.tar.gz -C /tmp \
    && mv "/tmp/k6-${K6_VERSION}-linux-${ARCH}/k6" /usr/local/bin/k6 \
    && rm -rf /tmp/k6.tar.gz "/tmp/k6-${K6_VERSION}-linux-${ARCH}"

# Ensure a non-root 'dev' user exists with UID 1000 (handles Ubuntu 24.04 pre-existing 'ubuntu' user)
RUN if id -u 1000 >/dev/null 2>&1; then \
        EXISTING_USER="$(id -un 1000)"; \
        EXISTING_GROUP="$(id -gn 1000)"; \
        if [ "$EXISTING_GROUP" != "dev" ]; then groupmod -n dev "$EXISTING_GROUP"; fi; \
        if [ "$EXISTING_USER" != "dev" ]; then usermod -l dev "$EXISTING_USER"; fi; \
        mkdir -p /home/dev && usermod -d /home/dev -s /bin/bash dev; \
    else \
        groupadd --gid 1000 dev && \
        useradd --uid 1000 --gid 1000 -m -s /bin/bash dev; \
    fi \
    && echo "dev ALL=(ALL) NOPASSWD:ALL" > /etc/sudoers.d/dev \
    && chmod 0440 /etc/sudoers.d/dev \
    && mkdir -p /workspace /home/dev/.gradle /home/dev/.npm \
    && chown -R 1000:1000 /workspace /home/dev

USER dev
WORKDIR /workspace

CMD ["/bin/bash"]
