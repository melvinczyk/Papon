#!/bin/bash
# The title cards with no game: lettered (title_cards.py), moved by client/TitleCard, drawn over the shots in build/fight/cards_bg. build/fight/card_<name>.{mp4,jpg}
set -e
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 17)}"
OUT=build/fight/classes; CP="$OUT:src/main/resources:$(cat build/finale/sim.classpath)"
"$JAVA_HOME/bin/javac" -nowarn -proc:none -d "$OUT" -cp "$CP" src/main/java/com/groid/papon/client/TitleCard.java src/test/java/com/groid/papon/fight/CardDraw.java
"$JAVA_HOME/bin/java" -cp "$CP" com.groid.papon.fight.CardDraw
python3.11 tools/title_preview.py
