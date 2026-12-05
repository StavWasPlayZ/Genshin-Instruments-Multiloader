#!/bin/bash
# Usage: start-client.sh [-w <workspace>] <argv file> <run dir> <log> [extra args]
# Opens the game without focus, silently on the given Hyprland workspace (8 by default; Even More Instruments
# uses 9), then waits until its sound engine has started. On Omarchy, the workspace is switched to the dwindle
# layout first, so the game windows tile side by side.
T=$(cd "$(dirname "$0")" && pwd)
WS=8
if [ "$1" = "-w" ]; then
    WS=$2
    shift 2
fi
# Hyprland runs the command from its own working directory, so relative paths must be resolved here
ARGV=$(realpath -m "$1"); RUN=$(realpath -m "$2"); LOG=$(realpath -m "$3")

if command -v omarchy >/dev/null && [ "$(omarchy hyprland workspace layout current "$WS")" != dwindle ]; then
    hyprctl eval "o.workspace_mode({ workspace = \"$WS\", mode = \"dwindle\" })" >/dev/null
fi

# Forge's early loading window can fail its handoff under load, and the error dialog it then opens
# ignores the workspace rule, so Forge clients start without it
if grep -q -- '-Dfml\.' "$ARGV"; then
    FML="$RUN/config/fml.toml"
    if [ -f "$FML" ]; then
        sed -i 's/^earlyWindowControl = .*/earlyWindowControl = false/' "$FML"
    else
        mkdir -p "$RUN/config" && echo 'earlyWindowControl = false' > "$FML"
    fi
fi

RULES='no_initial_focus = true, suppress_event = "activate activatefocus fullscreen maximize"'
RULES="workspace = \"$WS silent\", $RULES"

hyprctl eval "hl.exec_cmd(\"$T/launch-java.sh $ARGV $RUN $LOG ${*:4}\", { $RULES })"
for i in $(seq 1 40); do sleep 3; grep -q "Sound engine started" "$LOG" 2>/dev/null && break; done
sleep 2
