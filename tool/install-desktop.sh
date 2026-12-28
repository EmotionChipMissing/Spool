#!/bin/sh
# Run after moving the extracted directory to its permanent home.
set -eu
dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
data=${XDG_DATA_HOME:-"$HOME/.local/share"}
case "$data" in /*) ;; *) echo "XDG_DATA_HOME must be absolute" >&2; exit 1 ;; esac
test -x "$dir/Spool" && test -r "$dir/content/Spool.png" || {
    echo 'Keep this script beside Spool and the content folder.' >&2
    exit 1
}
# The desktop entry specification unescapes string values before parsing Exec.
if printf '%s' "$dir" | LC_ALL=C grep -q '[[:cntrl:]]' || [ "$(printf '%s' "$dir" | wc -l)" -gt 0 ]; then
    echo 'Choose a directory without control characters.' >&2
    exit 1
fi
program=$(printf '%s/Spool' "$dir" | sed 's/["`$\\]/\\&/g;s/\\/\\\\/g;s/%/%%/g')
apps="$data/applications"
icons="$data/icons/hicolor/512x512/apps"
mkdir -p "$apps" "$icons"
install -m 644 "$dir/content/Spool.png" "$icons/Spool.png"
for image in "$dir"/content/launcher/*.png; do
    [ -f "$image" ] || continue
    size=${image##*/}
    size=${size%.png}
    case "$size" in *[!0-9]*|'') continue ;; esac
    target="$data/icons/hicolor/${size}x${size}/apps"
    mkdir -p "$target"
    install -m 644 "$image" "$target/Spool.png"
done
entry=$(mktemp "$apps/Spool.XXXXXXXX")
trap 'rm -f -- "$entry"' EXIT
cat > "$entry" <<EOF
[Desktop Entry]
Type=Application
Name=Spool
Comment=Design and print thermal labels
Exec="$program"
Icon=Spool
StartupWMClass=Spool
Terminal=false
Categories=Graphics;
EOF
chmod 644 "$entry"
mv -f -- "$entry" "$apps/Spool.desktop"
echo "Installed $apps/Spool.desktop"
