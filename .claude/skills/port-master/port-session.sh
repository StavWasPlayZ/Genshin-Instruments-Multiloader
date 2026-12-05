#!/bin/bash
# Opens and closes the port-master's porting sessions: Claude Code in Omarchy's default terminal, always
# on Hyprland workspace 1, without taking focus. One session per mod at a time; its window class is the
# session name (gi-port / emi-port), which is how stop and status find it.
#
# Usage: port-session.sh start <gi|emi> <prompt>   open a session that starts with <prompt>
#        port-session.sh stop <gi|emi>             close its terminal (the conversation is kept)
#        port-session.sh status                    list open porting sessions
set -euo pipefail

WS=1

repo() {
    case $1 in
        gi) echo "$HOME/IdeaProjects/Genshin-Instruments-Multiloader" ;;
        emi) echo "$HOME/IdeaProjects/Even-More-Instruments-Multiloader" ;;
        *) echo "unknown mod: $1 (gi or emi)" >&2; exit 2 ;;
    esac
}

# PIDs of the terminal windows with the given class
pids() {
    hyprctl clients -j | python3 -c '
import json, sys
print(*[c["pid"] for c in json.load(sys.stdin) if c["class"] == sys.argv[1]])' "$1"
}

case ${1:-} in
    start)
        [ $# -eq 3 ] || { echo "usage: $0 start <gi|emi> <prompt>" >&2; exit 2; }
        dir=$(repo "$2")
        name="$2-port"
        [ -z "$(pids "$name")" ] || { echo "$name is already open" >&2; exit 1; }
        # The prompt goes through a file, so it needs no quoting inside the Lua call below
        prompt_file=$(mktemp -p "${XDG_RUNTIME_DIR:-/tmp}" "$name.XXXXXX")
        printf '%s' "$3" > "$prompt_file"
        self=$(readlink -f "$0")
        claude_bin=$(command -v claude)
        hyprctl eval "hl.exec_cmd(\"omarchy-launch-terminal --dir=$dir --app-id=$name -- $self run $name $prompt_file $claude_bin\", { workspace = \"$WS silent\", no_initial_focus = true })" >/dev/null
        for _ in $(seq 1 20); do
            sleep 1
            if [ -n "$(pids "$name")" ]; then
                echo "$name open on workspace $WS"
                exit 0
            fi
        done
        echo "$name did not open" >&2
        exit 1
        ;;
    run)
        # Inside the new terminal
        prompt=$(cat "$3")
        rm -f "$3"
        exec "$4" -n "$2" --permission-mode auto "$prompt"
        ;;
    stop)
        [ $# -eq 2 ] || { echo "usage: $0 stop <gi|emi>" >&2; exit 2; }
        repo "$2" >/dev/null
        name="$2-port"
        p=$(pids "$name")
        if [ -z "$p" ]; then
            echo "$name is not open"
            exit 0
        fi
        # shellcheck disable=SC2086 # one or more PIDs
        kill $p
        for _ in $(seq 1 20); do
            sleep 1
            if [ -z "$(pids "$name")" ]; then
                echo "$name closed"
                exit 0
            fi
        done
        echo "$name did not close" >&2
        exit 1
        ;;
    status)
        hyprctl clients -j | python3 -c '
import json, sys
for c in json.load(sys.stdin):
    if c["class"] in ("gi-port", "emi-port"):
        print(c["class"], "pid", c["pid"], "workspace", c["workspace"]["name"])'
        ;;
    *)
        sed -n '2,9p' "$0"
        exit 2
        ;;
esac
