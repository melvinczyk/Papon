#!/bin/bash
# Measured checks of the finale's acting rigs (tools/java/RigCheck.java) on the simulator's classes: tools/rig_check.sh ignis | bout [all]
set -e
cd "$(dirname "$0")/.."
J="$(/usr/libexec/java_home -v 17)/bin"
C=build/finale/simclasses
CP="$C:src/main/resources:build/finale/lib/mclib-20.jar:$(cat build/finale/sim.classpath)"
"$J/javac" -nowarn -proc:none -d "$C" -cp "$CP" tools/java/RigCheck.java
"$J/java" -cp "$CP" com.groid.papon.finale.RigCheck "$@"
