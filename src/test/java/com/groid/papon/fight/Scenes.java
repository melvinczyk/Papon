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

    /** Scene 5 (Cinematic.taleShot, from panel 121). */
    static final Spec TALE = new Spec("tale", 121, List.of(
            p("thrown", Size.FULL, "him", "break:cam.speed", "break:cam.jerk", "break:edit.length", "break:cont.jump", "dutch", "establishing"), p("flat", Size.MEDIUM, "him", "dutch"), p("breath", Size.MEDIUM, "him"), p("silence", Size.FULL, "him", "dominant"),
            p("the scar", Size.CLOSE, "him", "break:comp.frame", "break:comp.head"), p("reopened", Size.MEDIUM, "him"), p("jaws", Size.MEDIUM, "singer"),
            p("up", Size.MEDIUM, "him"), p("cough", Size.CLOSE, "him"), p("how", Size.MEDIUM, "him", "dominant"),
            p("reach", Size.MEDIUM, "him"), p("the fire", Size.CLOSE, "him", "break:comp.frame", "break:comp.head", "break:size.intent", "dominant"), p("nothing notable", Size.MEDIUM, "him"), p("the head", Size.CLOSE, "head", "break:comp.head", "break:comp.frame"), p("ask", Size.CLOSE, "him"),
            p("walk", Size.CLOSE, "him"), p("alone", Size.FULL, "him"), p("looks up", Size.MEDIUM, "him", "break:cont.direction"), p("the throne", Size.FULL, "throne", "dominant", "break:cont.direction", "break:act.speaker"), p("warm", Size.CLOSE, "him", "break:edit.line_cut"),
            p("carved", Size.MEDIUM, "him"), p("the stone", Size.CLOSE, "stone", "break:comp.head", "break:comp.frame", "break:act.speaker"), p("the warrior", Size.FULL, "him", "break:comp.frame", "dominant"), p("both", Size.MEDIUM, "him"), p("coupon", Size.CLOSE, "him", "break:cont.direction"), p("were you", Size.CLOSE, "him"),
            p("the sea", Size.MEDIUM, "him"), p("his friend", Size.MEDIUM, "him", "break:edit.line_cut"), p("a god", Size.FULL, "him", "dominant", "break:comp.frame"), p("gates", Size.FULL, "him"), p("arms open", Size.MEDIUM, "him"), p("lights", Size.MEDIUM, "him", "dominant", "break:edit.line_cut"),
            p("turns", Size.CLOSE, "him", "dominant"), p("his mistake", Size.CLOSE, "him"), p("the moon", Size.WIDE, "moon", "break:comp.frame", "break:cont.direction"), p("going out", Size.FULL, "him"), p("lit", Size.MEDIUM, "moon", "break:comp.frame", "break:comp.head", "break:cont.direction", "dominant"), p("on his face", Size.MEDIUM, "him"),
            p("the prophecy", Size.CLOSE, "him"), p("la luna", Size.CLOSE, "him"), p("under it", Size.FULL, "him", "dominant", "break:cont.direction")),
            com.groid.papon.boss.TaleCues.CUES, List.<Object[]>of(new Object[]{BossState.P4_IGNIS, "p4.throw", "him"}), Set.of(), Set.of());

    /** Scene 6 (Cinematic.guardianShot, from panel 170). */
    static final Spec GUARDIAN = new Spec("guardian", 170, List.of(
            p("turns", Size.MEDIUM, "him", "establishing"), p("made for", Size.CLOSE, "him", "break:cont.direction"),
            p("under the moon", Size.MEDIUM, "him", "dominant"), p("the moon", Size.MEDIUM, "moon", "break:comp.frame", "break:comp.head", "break:cont.direction", "dominant"), p("its light", Size.CLOSE, "him", "break:cont.direction"),
            p("souls", Size.WIDE, "him", "dominant", "establishing"), p("bones", Size.MEDIUM, "fan", "break:comp.head", "break:cont.direction"), p("rises", Size.MEDIUM, "him"), p("the band", Size.MEDIUM, "singer", "dominant"), p("my bones", Size.MEDIUM, "gordo", "break:cont.direction"),
            p("one left", Size.CLOSE, "singer"), p("nods back", Size.MEDIUM, "him"), p("his soul", Size.WIDE, "him", "break:comp.frame", "dominant"), p("feel", Size.CLOSE, "him"), p("all of it", Size.MEDIUM, "him", "dominant"),
            p("black", Size.CLOSE, "him", "dominant", "break:edit.length"), p("off him", Size.MEDIUM, "him", "dominant"), p("eyes", Size.EXTREME, "him", "dominant", "break:edit.line_cut"),
            p("ALL OF IT", Size.WIDE, "him", "dominant", "establishing", "break:cam.speed", "break:cam.jerk", "break:comp.frame"), p("hero", Size.FULL, "him", "dominant", "break:edit.line_cut"), p("look at him", Size.FULL, "singer", "break:cont.direction", "break:cont.jump"),
            p("a bow", Size.MEDIUM, "him", "break:cont.jump"), p("the string", Size.MEDIUM, "him"), p("the moon shot", Size.FULL, "him", "dominant", "break:comp.frame", "break:cont.direction"), p("calls", Size.MEDIUM, "him", "break:cont.direction"), p("both", Size.FULL, "him", "dominant"),
            p("out of the smoke", Size.MEDIUM, "serpent", "dominant", "break:cont.jump", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cam.turn"), p("over him", Size.FULL, "him", "dominant", "break:comp.frame", "break:cont.direction"), p("ay", Size.CLOSE, "him"), p("round", Size.WIDE, "him", "dominant", "establishing", "break:comp.frame", "break:cont.direction"),
            p("talking", Size.MEDIUM, "him", "break:cont.direction"),
            p("over to them", Size.FULL, "him", "establishing"), p("here he comes", Size.MEDIUM, "him"), p("the two of them", Size.FULL, "him", "dominant"), p("one last song", Size.CLOSE, "him", "break:cont.direction"),
            p("goodbye", Size.CLOSE, "violin", "break:cont.direction"), p("and you", Size.CLOSE, "singer"), p("all of us", Size.MEDIUM, "trumpet", "break:comp.frame"), p("listo", Size.CLOSE, "singer", "break:cont.direction"), p("brass", Size.FULL, "singer", "dominant", "break:comp.frame"),
            p("hey", Size.MEDIUM, "him", "break:cont.direction"), p("up they come", Size.WIDE, "him", "dominant", "break:cont.direction", "break:comp.frame"), p("the spin", Size.FULL, "him", "dominant"), p("the dip", Size.MEDIUM, "him"),
            p("come on", Size.CLOSE, "him", "break:cont.direction"), p("the house", Size.FULL, "him", "dominant", "break:cam.speed", "break:cam.jerk", "break:comp.frame"), p("one last dance", Size.EXTREME, "him", "dominant", "break:cam.speed", "break:cam.jerk", "break:cont.direction")),
            com.groid.papon.boss.GuardianCues.CUES, List.<Object[]>of(new Object[]{BossState.P4_HALFBAKED, "p4.flash", "him"}, new Object[]{BossState.P4_GOODTIME, "p4.erupt", "him"}), Set.of(BossState.P4_MUCHACHAS, BossState.P4_GOODTIME), Set.of("p4_bow", "p4_muchachas"));

    static final Map<String, Spec> BY_NAME = Map.of("god", GOD, "tale", TALE, "guardian", GUARDIAN);
}
