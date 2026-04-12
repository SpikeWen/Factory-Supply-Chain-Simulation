FROM ubuntu:24.04
MAINTAINER Group3
USER root
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update && apt-get -yq dist-upgrade \
  && apt-get install -yq --no-install-recommends \
     curl \
     wget \
     bzip2 \
     sudo \
     locales \
     ca-certificates \
     git \
     unzip \
     openjdk-21-jdk-headless \
     libharfbuzz0b \
     libpangoft2-1.0-0 \
     libpango-1.0-0 \
     fontconfig \
     libfreetype6 \
     emacs-nox \
  && rm -rf /var/lib/apt/lists/*
RUN echo "en_US.UTF-8 UTF-8" > /etc/locale.gen && \
    locale-gen
ARG LOCAL_USER_ID=1001
ARG LOCAL_GROUP_ID=1001
ENV USER_ID=${LOCAL_USER_ID}
ENV GROUP_ID=${LOCAL_GROUP_ID}
RUN if getent group "${GROUP_ID}" > /dev/null; then \
      true; \
    else \
      groupadd --gid "${GROUP_ID}" juser; \
    fi && \
    useradd --uid "${USER_ID}" --gid "${GROUP_ID}" --create-home --shell /bin/bash juser
WORKDIR /home/juser
USER juser
COPY --chown=juser scripts/emacs-bare.sh ./
RUN mkdir -p /home/juser/.emacs.d/dcoverage
COPY --chown=juser scripts/dcoverage.el /home/juser/.emacs.d/dcoverage/
RUN chmod u+x emacs-bare.sh && ./emacs-bare.sh
COPY --chown=juser build.gradle gradlew settings.gradle gradle.properties ./
COPY --chown=juser gradle gradle
RUN mkdir -p app
COPY --chown=juser app/build.gradle app/build.gradle
RUN chmod u+x gradlew
RUN ./gradlew resolveDependencies
COPY --chown=juser ./ ./
RUN chmod u+x gradlew scripts/*.sh
RUN ./gradlew assemble