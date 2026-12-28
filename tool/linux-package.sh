#!/bin/sh
# Add the optional freedesktop launcher installer to a Moi release tarball.
set -eu
if [ "$#" -ne 2 ]; then
    echo "Usage: $0 input.tar.gz output.tar.gz" >&2
    exit 2
fi
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
tar -xzf "$1" -C "$tmp"
test -x "$tmp/Spool"
test ! -e "$tmp/next"
test -r "$tmp/content/Spool.png"
install -m 755 "$(dirname -- "$0")/install-desktop.sh" "$tmp/install-desktop.sh"
tar -czf "$2" --owner=0 --group=0 -C "$tmp" Spool install-desktop.sh NOTICES.txt app.boot petite.boot content lib
