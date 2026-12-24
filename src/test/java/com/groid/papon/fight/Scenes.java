package com.groid.papon.fight;

import com.groid.cine.sim.Take.Size;
import com.groid.papon.boss.BossState;
import com.groid.papon.boss.GodCues;
import com.groid.papon.fight.SceneCritic.Panel;
import com.groid.papon.fight.SceneCritic.Spec;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The scenes {@link SceneCritic} judges, panel by panel as client/Cinematic cuts them. */
final class Scenes {
    private Scenes() {}

    private static Panel p(String name, Size size, String who, String... tags) { return new Panel(name, size, who, tags); }

    /** Scene 4 (Cinematic.godShot, from panel 80). */
    static final Spec GOD = new Spec("god", 80, List.of(
            p("quiet", Size.MEDIUM, "him", "establishing"), p("boots", Size.CLOSE, "him", "break:comp.frame", "break:comp.head"), p("lights", Size.WIDE, "him", "dominant"), p("last", Size.MEDIUM, "him"),
            p("dark", Size.FULL, "him", "dominant"), p("dust", Size.MEDIUM, "him"), p("hand", Size.CLOSE, "him", "break:comp.frame", "break:comp.head"), p("arm", Size.CLOSE, "him", "break:comp.head"), p("face", Size.CLOSE, "him"),
            p("round", Size.MEDIUM, "him"), p("fingers", Size.CLOSE, "him", "break:cont.direction", "break:comp.frame", "break:comp.head"), p("side", Size.MEDIUM, "him", "dominant"), p("sing", Size.MEDIUM, "him"), p("lighters", Size.MEDIUM, "him", "dominant"), p("chord", Size.MEDIUM, "him", "dominant"),
            p("stands", Size.FULL, "him", "dominant"), p("band", Size.MEDIUM, "singer"), p("no", Size.MEDIUM, "him"), p("god", Size.MEDIUM, "him", "dominant"),
            p("mystyle", Size.MEDIUM, "him"), p("throw", Size.MEDIUM, "him"), p("home", Size.MEDIUM, "singer", "break:comp.frame", "break:cam.turn"), p("knew", Size.CLOSE, "him"),
            p("whistle", Size.CLOSE, "him"), p("gate", Size.FULL, "car", "break:cont.jump"), p("in", Size.MEDIUM, "him"), p("bumper", Size.MEDIUM, "car", "break:comp.head"), p("well", Size.CLOSE, "him"),
            p("pat", Size.MEDIUM, "him"), p("up", Size.MEDIUM, "him", "dominant"), p("fold", Size.MEDIUM, "him"), p("ball", Size.CLOSE, "him"), p("away", Size.MEDIUM, "him", "dominant"),
            p("donut", Size.FULL, "him", "dominant", "establishing"), p("eyes shut", Size.MEDIUM, "him"), p("new", Size.MEDIUM, "him"), p("purple", Size.MEDIUM, "car"), p("smudge", Size.MEDIUM, "him"),
            p("nobody", Size.FULL, "him", "dominant"), p("GO", Size.MEDIUM, "him", "break:cam.speed", "break:cam.jerk", "break:edit.length", "dutch"), p("him?", Size.MEDIUM, "singer", "break:edit.length", "dutch"),
            p("dance", Size.MEDIUM, "him")),
            GodCues.CUES, List.of(new Object[]{BossState.P3_SERENADE, "serenade.last", "him"}, new Object[]{BossState.P3_CRUSH, "crush.palm", "him"}, new Object[]{BossState.P3_GO, "go.go", "him"}),
            Set.of(BossState.P3_SERENADE), Set.of("go"));

    static final Map<String, Spec> BY_NAME = Map.of("god", GOD);
}
