#!/usr/bin/env bash
# usage: scripts/new-service.sh <artifact> <package> <port> <extra start.spring.io dependency ids, comma-separated>
set -euo pipefail
name=$1; pkg=$2; port=$3; extra=$4
base=web,actuator,validation,oauth2-resource-server,testcontainers
[ -d "services/$name" ] && { echo "services/$name already exists"; exit 1; }
boot=$(curl -s -H 'Accept: application/vnd.initializr.v2.2+json' https://start.spring.io | jq -r '.bootVersion.default')
curl -fsSG https://start.spring.io/starter.zip -d type=maven-project -d language=java \
  -d javaVersion=25 -d bootVersion="$boot" -d groupId=com.hofaabasics -d artifactId="$name" \
  -d packageName="com.hofaabasics.$pkg" -d dependencies="$base,$extra" -o "/tmp/$name.zip"
unzip -q "/tmp/$name.zip" -d "services/$name" && rm "/tmp/$name.zip"
cd "services/$name"
rm -rf mvnw mvnw.cmd .mvn HELP.md .gitignore .gitattributes    # one wrapper and one .gitignore, at the root
perl -0pi -e 's#<parent>.*?</parent>#<parent>\n\t\t<groupId>com.hofaabasics</groupId>\n\t\t<artifactId>hofaabasics</artifactId>\n\t\t<version>0.1.0-SNAPSHOT</version>\n\t\t<relativePath>../../pom.xml</relativePath>\n\t</parent>#s' pom.xml
perl -0pi -e 's#\s*<dependency>\s*<groupId>org\.springframework\.modulith</groupId>\s*<artifactId>spring-modulith-(starter-jpa|starter-mongodb|events-kafka)</artifactId>.*?</dependency>##sg' pom.xml
rm -f src/main/resources/application.properties
printf 'server.port: %s\nspring.application.name: %s\n' "$port" "$name" > src/main/resources/application.yml
echo "created services/$name on port $port (Spring Boot $boot)"
