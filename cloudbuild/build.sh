#!/bin/bash

echo "Setting maven creds for Google Artifact Registry (secret: maven-settings)"
mkdir -p ~/.m2
printf '%s' "$MAVEN_SETTINGS" > ~/.m2/settings.xml

echo "Setting npm creds"
echo @hti-ui:registry=https://europe-west1-npm.pkg.dev/hti-build/hti-npm/ > ~/.npmrc
echo @hti-auth:registry=https://europe-west1-npm.pkg.dev/hti-build/hti-npm/ >> ~/.npmrc
echo //europe-west1-npm.pkg.dev/hti-build/hti-npm/:_password=$GOOGLE_ARTIFACT_PASSWORD >> ~/.npmrc
echo //europe-west1-npm.pkg.dev/hti-build/hti-npm/:username=_json_key_base64 >> ~/.npmrc
echo //europe-west1-npm.pkg.dev/hti-build/hti-npm/:email=not.valid@email.com >> ~/.npmrc
echo //europe-west1-npm.pkg.dev/hti-build/hti-npm/:always-auth=true >> ~/.npmrc


echo "Starting update and upgrade"
apt update
apt ugrade -Y

echo "install curl"
apt-get install -y curl
echo "Curl version "
curl --version

echo "Installing Node"
curl -fsSL https://deb.nodesource.com/setup_16.x | bash -
apt install -y nodejs
echo "Node Version"
node -v

echo "Installing Yarn"
npm install -y yarn --global --force
echo "Yarn Version"
yarn -v
#echo "Running Yarn"
#yarn

echo "is pip3 installed?"
apt install -y python3-pip
pip3 install numpy
pip3 show numpy



echo "Starting build"
../bin/build

