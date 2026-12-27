#!/usr/bin/env bash
# Instala un JDK 25 dentro del proyecto: el runner `cloudrun` no trae Java y no admite image:.
# Uso: scripts/ci-jdk.sh <carpeta>. Si la caché ya tiene esta versión, no descarga nada.
set -euo pipefail

VERSION="25.0.5.1+2"
SHA256="760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0"
URL="https://github.com/adoptium/temurin25-binaries/releases/download/jdk-${VERSION/+/%2B}/OpenJDK25U-jdk_x64_linux_hotspot_${VERSION/+/_}.tar.gz"

target="$1"
if [ -f "$target/.version" ] && [ "$(cat "$target/.version")" = "$VERSION" ]; then
  echo "JDK $VERSION ya está en la caché"
  exit 0
fi

archive="$(mktemp)"
trap 'rm -f "$archive"' EXIT
echo "Descargando Temurin JDK $VERSION"
if command -v curl >/dev/null; then
  curl -fsSL --retry 3 -o "$archive" "$URL"
else
  wget -q -O "$archive" "$URL"
fi
echo "$SHA256  $archive" | sha256sum -c - >/dev/null || { echo "La suma SHA-256 del JDK no coincide"; exit 1; }

rm -rf "$target"
mkdir -p "$target"
tar -xzf "$archive" -C "$target" --strip-components=1
echo "$VERSION" > "$target/.version"
