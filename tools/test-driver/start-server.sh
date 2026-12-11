#!/bin/bash
# Usage: start-server.sh [-p <port>] <argv file> <run dir>
# Starts a dedicated dev server (Fabric or NeoForge, from an argv captured like a client's) in the background,
# always with nogui. Console commands go through <run dir>/console.fifo, output to <run dir>/server.out, and its
# PID to <run dir>/server.pid. -p sets the port, for when 25565 is taken.
PORT=
if [ "$1" = "-p" ]; then
    PORT=$2
    shift 2
fi
ARGV=$(realpath -m "$1"); R=$(realpath -m "$2")
mapfile -t CMD < "$ARGV"

# Loom's server run already passes nogui; ModDevGradle's has it in its program args file
printf '%s\n' "${CMD[@]}" | grep -qx nogui || CMD+=(nogui)
[ -n "$PORT" ] && CMD+=(--port "$PORT")

# For FML loaders, MOD_CLASSES mirrors -Dfml.modFolders (as in launch-java.sh)
MF=$(printf '%s\n' "${CMD[@]}" | sed -n 's/^-Dfml.modFolders=//p')
[ -n "$MF" ] && export MOD_CLASSES="$MF"

mkdir -p "$R"
[ -p "$R/console.fifo" ] || mkfifo "$R/console.fifo"
cd "$R"
# Keep the fifo open for writing, so the server's stdin never sees EOF
( exec 3<>console.fifo; exec "${CMD[@]}" <&3 > server.out 2>&1 ) &
echo $! > server.pid
