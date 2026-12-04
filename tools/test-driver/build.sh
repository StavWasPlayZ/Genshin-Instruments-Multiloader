#!/bin/bash
# Builds the test-driver jars from the classpaths dumped by dump.init.gradle and installs them in the run dirs.
set -e
T=$(cd "$(dirname "$0")" && pwd); W=$(cd "$T/../.." && pwd)
J=$HOME/.jdks/openjdk-23.0.2/bin
cd "$T"
rm -rf build/cls && mkdir -p build/cls/fabric build/cls/forge build/cls/midi
$J/javac --release 17 -nowarn -d build/cls/fabric -cp "$(cat build/dump/fabric-compile.cp)" core/gidriver/*.java fabric/gidriver/*.java
$J/javac --release 17 -nowarn -d build/cls/forge -cp "$(cat build/dump/forge-compile.cp)" core/gidriver/*.java forge/gidriver/*.java
$J/javac --release 17 -d build/cls/midi midi/gidriver/midi/*.java
$J/jar cf build/gidriver-fabric.jar -C build/cls/fabric . -C build/cls/midi . -C res-fabric . -C res-midi .
$J/jar cf build/gidriver-forge.jar -C build/cls/forge . -C res-forge .
mkdir -p $W/fabric/run/mods $W/forge/run/mods
cp build/gidriver-fabric.jar $W/fabric/run/mods/
cp build/gidriver-forge.jar $W/forge/run/mods/
echo built
