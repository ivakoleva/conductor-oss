#!/bin/bash

set -ex

START=$(date +%s)
GIT_TAG_VERSION="v2.1.0-${bamboo_buildNumber}";

# Provide backwards compatability with bamboo
if ! [ -z "${bamboo_capability_system_jdk_ADP_JDK17}" ]; then
  export JAVA_HOME=${bamboo_capability_system_jdk_ADP_JDK17}
fi

echo "starting build... "
./gradlew clean build
echo "done with build..."

echo "uploading jars to artifactory..."
./gradlew publishConductorPublicationToDpaArtifactoryRepository
echo "done uploading jars to artifactory..."

if [ "${bamboo_planRepository_branchName}" == "develop" ] && [ -z "$GITHUB_ACTION" ]; then
  echo "tagging git with release version..."
  export GIT_SSH_COMMAND="ssh -i ~/.ssh/prototype_rw.key" && git tag -a $GIT_TAG_VERSION -m 'Service release $GIT_TAG_VERSION' && git push origin $GIT_TAG_VERSION
  echo "done tagging git with release version..."
fi
