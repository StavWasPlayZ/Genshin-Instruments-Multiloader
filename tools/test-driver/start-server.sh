#!/bin/bash
# Dedicated Fabric dev server in fabric/run-server; console commands via run-server/console.fifo
T=$(cd "$(dirname "$0")" && pwd); W=$(cd "$T/../.." && pwd); R=$W/fabric/run-server
[ -p $R/console.fifo ] || mkfifo $R/console.fifo
mapfile -t CMD < $T/build/fabric-server.argv
cd $R
# keep the fifo open for writing so the server's stdin never sees EOF
( exec 3<>$R/console.fifo; exec "${CMD[@]}" <&3 > $R/server.out 2>&1 ) &
echo $! > $R/server.pid
