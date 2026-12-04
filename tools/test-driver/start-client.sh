#!/bin/bash
# Usage: start-client.sh [-w <workspace>] <argv file> <run dir> <log> [extra args]
# Opens the game without focus, on the given Hyprland workspace (silently) or else the current one,
# then waits until its sound engine has started.
T=$(cd "$(dirname "$0")" && pwd)
WS=
if [ "$1" = "-w" ]; then
    WS=$2
    shift 2
fi

RULES='no_initial_focus = true, suppress_event = "activate activatefocus fullscreen maximize"'
[ -n "$WS" ] && RULES="workspace = \"$WS silent\", $RULES"

hyprctl eval "hl.exec_cmd(\"$T/launch-java.sh $1 $2 $3 ${*:4}\", { $RULES })"
for i in $(seq 1 40); do sleep 3; grep -q "Sound engine started" "$3" 2>/dev/null && break; done
sleep 2
