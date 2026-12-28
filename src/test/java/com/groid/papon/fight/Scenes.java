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

    /** Scene 4 (Cinematic.godShot, from panel 400). */
    static final Spec GOD = new Spec("god", 400, List.of(
            p("quiet", Size.MEDIUM, "him", "establishing"), p("boots", Size.CLOSE, "him", "break:comp.frame", "break:comp.head"), p("lights", Size.WIDE, "him", "dominant"), p("last", Size.MEDIUM, "him"),
            p("dark", Size.FULL, "him", "dominant"), p("dust", Size.MEDIUM, "him"),
            p("first strum", Size.CLOSE, "him", "break:comp.frame", "break:comp.head"), p("up the arm", Size.MEDIUM, "him"), p("the sun", Size.WIDE, "him", "dominant", "establishing"), p("round", Size.MEDIUM, "him"), p("shut", Size.CLOSE, "him"), p("his voice", Size.CLOSE, "him"), p("lighters", Size.FULL, "him", "dominant", "break:cont.direction"),
            p("off the ground", Size.MEDIUM, "him", "dominant", "break:cont.direction"), p("the breath", Size.CLOSE, "him"), p("the wings", Size.FULL, "him", "dominant", "break:edit.length", "break:cam.speed", "break:cam.jerk", "break:comp.frame", "dutch"), p("the stadium", Size.WIDE, "him", "dominant", "establishing"),
            p("them", Size.MEDIUM, "fan", "break:comp.head", "break:comp.frame", "break:cont.direction"), p("cannot stop", Size.FULL, "him", "dominant", "break:cont.direction"), p("round him", Size.FULL, "him", "dominant", "break:cont.direction", "dutch"), p("a fist", Size.MEDIUM, "him"), p("no", Size.CLOSE, "him"), p("god", Size.FULL, "him", "dominant", "break:cam.speed", "break:cam.jerk", "dutch"),
            p("mystyle", Size.MEDIUM, "him"), p("throw", Size.MEDIUM, "him"), p("home", Size.MEDIUM, "singer", "break:comp.frame", "break:cam.turn"), p("knew", Size.CLOSE, "him"),
            p("whistle", Size.CLOSE, "him"), p("gate", Size.FULL, "car", "break:cont.jump"), p("in", Size.MEDIUM, "him"), p("bumper", Size.MEDIUM, "car", "break:comp.head"), p("well", Size.CLOSE, "him"),
            p("pat", Size.MEDIUM, "him"), p("up", Size.MEDIUM, "him", "dominant"), p("fold", Size.MEDIUM, "him"), p("ball", Size.CLOSE, "him"), p("between his fingers", Size.CLOSE, "him", "break:cam.jerk"), p("away", Size.FULL, "him", "dominant", "break:edit.length", "break:comp.frame", "break:cont.jump"),
            p("the sky", Size.FULL, "car", "dominant", "break:cont.direction", "break:cont.jump", "break:comp.frame", "break:comp.head", "break:cam.jerk", "dutch"), p("its lamps", Size.MEDIUM, "car", "break:comp.head", "break:cont.direction"), p("down", Size.FULL, "car", "dominant", "break:edit.length", "break:comp.frame", "break:comp.head", "break:cam.turn", "break:cont.direction", "break:cont.jump"),
            p("behind him", Size.MEDIUM, "him", "dominant", "break:edit.length", "break:cont.direction", "dutch"), p("rubber", Size.MEDIUM, "car", "break:edit.length", "break:comp.head", "break:comp.frame", "break:cont.direction"), p("out from behind him", Size.WIDE, "car", "break:comp.head", "break:comp.frame", "break:cont.jump", "break:edit.length", "break:cont.direction"), p("beside it", Size.MEDIUM, "car", "break:cam.speed", "break:cam.jerk", "break:cam.turn", "break:comp.head", "break:comp.frame", "break:cont.direction", "break:cont.jump", "dutch"),
            p("the ring", Size.WIDE, "him", "dominant", "establishing", "dutch", "break:cont.jump"), p("he can hear it", Size.MEDIUM, "him", "break:cont.jump"), p("its mark", Size.FULL, "him", "dominant"), p("new", Size.MEDIUM, "him"), p("purple", Size.MEDIUM, "car", "break:cont.direction"), p("the pair of them", Size.FULL, "him", "dominant", "break:cont.direction"), p("smudge", Size.MEDIUM, "him"),
            p("well?", Size.MEDIUM, "him", "dominant", "break:cont.direction"), p("me?", Size.MEDIUM, "singer", "break:cont.direction", "break:comp.frame", "dutch"), p("waiting", Size.MEDIUM, "him", "break:cont.direction"), p("all of them", Size.FULL, "singer", "break:edit.length", "break:cont.direction", "break:edit.line_cut"), p("GO", Size.MEDIUM, "him", "break:cont.direction", "break:cam.speed", "break:cam.jerk", "break:edit.length", "dutch"), p("him?", Size.FULL, "singer", "break:edit.length", "break:cont.direction", "dutch"), p("his glasses", Size.CLOSE, "singer", "break:cont.direction"),
            p("dance", Size.MEDIUM, "him")),
            GodCues.CUES, List.of(new Object[]{BossState.P3_SERENADE, "serenade.last", "him"}, new Object[]{BossState.P3_ASCEND, "ascend.word", "him"}, new Object[]{BossState.P3_CRUSH, "crush.palm", "him"}, new Object[]{BossState.P3_CRUSH, "crush.open", "car"}, new Object[]{BossState.P3_GO, "go.go", "him"}),
            Set.of(BossState.P3_SERENADE, BossState.P3_ASCEND), Set.of("go"));

    /** Scene 5 (Cinematic.taleShot, from panel 520). */
    static final Spec TALE = new Spec("tale", 520, List.of(
            p("thrown", Size.FULL, "him", "break:cam.speed", "break:cam.jerk", "break:edit.length", "break:cont.jump", "dutch", "establishing"), p("flat", Size.MEDIUM, "him", "dutch"), p("silence", Size.FULL, "him", "dominant"), p("it tears", Size.CLOSE, "him", "dominant", "break:comp.frame", "break:comp.head"), p("reopened", Size.CLOSE, "him"),
            p("he cannot believe it", Size.CLOSE, "singer", "dominant", "break:edit.length", "break:cont.direction"), p("up", Size.MEDIUM, "him"), p("cough", Size.CLOSE, "him"), p("how", Size.CLOSE, "him", "dominant"), p("reach", Size.MEDIUM, "him"),
            p("whose it is", Size.CLOSE, "him", "break:comp.frame", "break:comp.head"), p("nothing notable", Size.MEDIUM, "him", "dominant"), p("about me", Size.CLOSE, "him", "break:cut.jump"), p("he knows", Size.CLOSE, "him", "dominant", "break:size.intent", "break:comp.head", "break:edit.line_cut"), p("my name", Size.CLOSE, "him"),
            p("and over his shoulder", Size.MEDIUM, "him", "dominant", "break:comp.frame", "break:cont.direction", "break:edit.line_cut", "break:edit.length"),
            p("in the sand", Size.MEDIUM, "head", "dominant", "break:comp.head", "break:comp.frame", "break:cont.direction", "break:act.speaker"), p("he is coming", Size.MEDIUM, "him", "break:cont.direction"), p("under it", Size.FULL, "him", "dominant", "establishing", "break:cont.direction"),
            p("no look", Size.CLOSE, "him", "break:cont.direction"), p("not one time", Size.MEDIUM, "throne", "dominant", "break:act.speaker", "break:cont.direction", "break:edit.line_cut"), p("coupon", Size.CLOSE, "him", "break:cont.direction"), p("real", Size.CLOSE, "him", "break:comp.frame", "break:comp.head", "break:act.speaker", "break:edit.line_cut", "break:size.intent", "break:comp.edge"), p("had to see", Size.MEDIUM, "him", "break:edit.line_cut", "break:cont.direction"),
            p("YOU", Size.CLOSE, "him", "dominant", "break:size.intent", "break:edit.line_cut", "break:cont.jump", "break:comp.head", "break:cont.direction"), p("before", Size.MEDIUM, "him", "break:cont.direction"), p("an old friend", Size.CLOSE, "him", "break:cont.direction", "break:edit.line_cut"),
            p("he listens", Size.MEDIUM, "singer", "break:act.speaker", "break:cont.direction", "break:edit.line_cut"), p("come home", Size.CLOSE, "him", "break:cont.direction", "break:edit.line_cut"), p("his gates", Size.FULL, "gate", "break:comp.frame", "break:comp.head", "break:act.speaker", "break:cont.direction", "break:edit.line_cut"), p("his gold", Size.FULL, "gold", "break:comp.frame", "break:comp.head", "break:act.speaker", "break:cont.direction", "break:edit.line_cut"),
            p("his city", Size.CLOSE, "fans", "break:edit.length", "break:comp.frame", "break:comp.head", "break:act.speaker", "break:cont.direction", "break:edit.line_cut"), p("his throne", Size.FULL, "throne", "break:edit.length", "break:comp.frame", "break:comp.head", "break:act.speaker", "break:cont.direction", "break:edit.line_cut"), p("everything", Size.WIDE, "him", "dominant", "establishing", "break:edit.line_cut", "break:cont.direction"),
            p("gets up", Size.CLOSE, "him"), p("closer", Size.MEDIUM, "him", "break:edit.line_cut"), p("the one", Size.CLOSE, "him", "break:edit.line_cut", "break:cont.direction"), p("from me", Size.EXTREME, "him", "dominant", "break:edit.line_cut"),
            p("the moon", Size.FULL, "moon", "break:comp.frame", "break:comp.head", "break:cont.direction", "dominant"), p("going out", Size.CLOSE, "him", "break:cont.jump", "break:cont.direction"), p("lit", Size.WIDE, "him", "dominant", "establishing", "break:comp.frame"), p("fulfilled", Size.CLOSE, "him", "break:edit.line_cut", "break:cont.direction"),
            p("ha", Size.MEDIUM, "him"), p("la luna", Size.CLOSE, "him", "break:cont.direction", "break:edit.line_cut"), p("under the moon", Size.FULL, "him", "dominant", "break:cont.direction")),
            com.groid.papon.boss.TaleCues.CUES, List.<Object[]>of(new Object[]{BossState.P4_IGNIS, "p4.throw", "him"}), Set.of(), Set.of());

    /** Scene 6 (Cinematic.guardianShot, from panel 600). */
    static final Spec GUARDIAN = new Spec("guardian", 600, List.of(
            p("my brothers", Size.MEDIUM, "him", "establishing"), p("my sisters", Size.MEDIUM, "fanM", "break:act.speaker", "break:cont.direction", "break:cont.jump"), p("last fight", Size.CLOSE, "him", "break:cont.direction"), p("alone", Size.CLOSE, "him"),
            p("they look", Size.MEDIUM, "b5", "break:cont.direction", "break:cont.jump"), p("tonight", Size.CLOSE, "him", "break:cont.direction"), p("hearts", Size.CLOSE, "him", "break:cam.roll"), p("souls", Size.FULL, "him", "dominant", "break:cont.direction", "break:comp.frame", "break:cam.roll"),
            p("strength", Size.CLOSE, "him", "dominant", "break:cont.direction"), p("the moon", Size.MEDIUM, "moon", "break:comp.frame", "break:comp.head", "break:cont.direction", "dominant"), p("on all of them", Size.WIDE, "him", "break:cont.direction", "break:comp.frame"),
            p("afraid", Size.MEDIUM, "fanW", "break:cont.direction", "break:cont.jump"), p("hold on", Size.MEDIUM, "fanE", "break:cont.direction", "break:cont.jump"), p("theirs go", Size.WIDE, "him", "dominant", "establishing", "break:cont.direction"), p("torn", Size.MEDIUM, "fan", "dominant", "break:cont.direction", "break:cont.jump"),
            p("in him", Size.MEDIUM, "him", "dominant", "break:cont.direction"),
            p("a trumpet", Size.CLOSE, "b1", "dominant", "break:cont.direction", "break:cont.jump"), p("the violins", Size.MEDIUM, "b5", "break:cont.direction", "break:cont.jump"), p("gordo", Size.CLOSE, "b9", "break:cont.direction", "break:cont.jump"),
            p("all of them", Size.MEDIUM, "b10", "dominant", "break:cont.direction", "break:cont.jump", "break:sight.primary"), p("the last", Size.CLOSE, "b12", "dominant", "break:cont.direction", "break:cont.jump"),
            p("face to face", Size.MEDIUM, "singer", "dominant", "establishing", "break:cont.direction", "break:cont.jump"), p("he does not", Size.CLOSE, "singer", "break:cont.direction"), p("nods back", Size.CLOSE, "him", "break:cont.direction"), p("his soul", Size.MEDIUM, "singer", "dominant", "break:cont.direction"),
            p("the last of them", Size.CLOSE, "him", "break:cont.direction"), p("in", Size.EXTREME, "him", "dominant", "break:edit.length", "break:cam.speed", "break:cam.jerk", "break:cam.push", "break:cont.jump", "break:cut.jump"),
            p("his heart", Size.MEDIUM, "him", "dominant", "break:edit.length", "break:cont.direction", "break:edit.line_cut"), p("somebody", Size.MEDIUM, "him", "dominant", "break:edit.length", "break:cut.jump"), p("I am", Size.CLOSE, "him", "dominant", "break:edit.length"), p("the final", Size.CLOSE, "him", "dominant", "break:cont.jump", "break:cut.jump"),
            p("ALL OF IT", Size.WIDE, "him", "dominant", "establishing", "break:cam.speed", "break:cam.jerk", "break:cam.roll", "break:comp.frame"), p("out of their minds", Size.MEDIUM, "fanD", "break:cont.direction", "break:cont.jump"), p("look at him", Size.FULL, "singer", "break:cont.direction", "break:cont.jump"),
            p("one knee", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:cont.jump"), p("his wings", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:comp.frame"), p("up", Size.FULL, "him", "dominant", "break:cont.direction"), p("smirk", Size.CLOSE, "him", "dominant"),
            p("a bow", Size.MEDIUM, "him", "break:cont.jump"), p("the string", Size.MEDIUM, "him"), p("the moon shot", Size.FULL, "him", "dominant", "break:comp.frame", "break:cont.direction", "break:edit.length"),
            p("its teeth", Size.ANY, "moon", "dominant", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump"), p("the moon...", Size.CLOSE, "violin", "break:cont.direction", "break:cont.jump"),
            p("before it", Size.FULL, "him", "dominant", "break:comp.frame", "break:cont.direction", "break:cont.jump", "break:edit.length"), p("somebody in it", Size.ANY, "moon", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump"),
            p("QUETZALCOATL", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:cont.jump"),
            p("the ground", Size.FULL, "him", "break:comp.frame", "break:cont.direction", "break:cont.jump", "break:cam.jerk", "break:cam.roll"),
            p("out of the moon", Size.ANY, "moon", "dominant", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.turn", "break:cam.speed", "break:cam.jerk", "break:cam.roll", "break:edit.line_cut"), p("it looks", Size.ANY, "serpent", "dominant", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.turn", "break:cam.speed", "break:cam.jerk", "break:cam.roll", "break:edit.line_cut"),
            p("over your head", Size.ANY, "serpent", "dominant", "break:sight.primary", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.turn", "break:cam.speed", "break:cam.jerk", "break:cam.roll", "break:edit.line_cut"),
            p("KUKULCAN", Size.MEDIUM, "him", "dominant", "break:comp.frame", "break:cont.direction", "break:cont.jump"), p("at you", Size.ANY, "serpent2", "dominant", "break:sight.primary", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.turn", "break:cam.speed", "break:cam.jerk", "break:cam.roll", "break:edit.line_cut"),
            p("the house", Size.ANY, "fanD", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.roll"),
            p("over the stands", Size.ANY, "serpent", "dominant", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.turn"),
            p("serpents", Size.CLOSE, "trumpet", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("round and round", Size.ESTABLISHING, "him", "dominant", "establishing", "break:comp.frame", "break:cont.direction", "break:cont.jump", "break:size.intent"), p("come down", Size.CLOSE, "him", "break:cont.direction", "break:cont.jump"),
            p("on its back", Size.ANY, "serpent2", "dominant", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:cont.jump", "break:cam.turn", "break:cam.speed", "break:cam.jerk", "break:edit.line_cut"),
            p("talking", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:cont.jump"), p("born for this", Size.CLOSE, "trumpet", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("to the bones", Size.CLOSE, "b1", "break:cont.direction", "break:cont.jump"), p("into each other", Size.MEDIUM, "trumpet", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("the last one", Size.MEDIUM, "coro", "break:cont.direction", "break:cont.jump", "break:comp.frame"), p("and he has not moved", Size.MEDIUM, "singer", "break:cont.direction", "break:cont.jump"),
            p("here he comes", Size.FULL, "him", "establishing", "break:cont.direction", "break:cont.jump", "break:comp.frame"), p("to him", Size.MEDIUM, "him", "break:cont.direction", "break:cont.jump"),
            p("the two of them", Size.FULL, "him", "dominant", "break:cont.direction", "break:cont.jump"), p("they bow", Size.WIDE, "singer", "dominant", "break:act.speaker", "break:cont.direction", "break:cont.jump", "break:comp.frame", "break:edit.line_cut"),
            p("one last song", Size.CLOSE, "him", "break:cont.direction", "break:cont.jump"), p("it has been", Size.CLOSE, "violin", "break:cont.direction", "break:cont.jump"),
            p("till the end", Size.CLOSE, "violin2", "break:cont.direction", "break:cont.jump"), p("and hold on", Size.MEDIUM, "violin", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("come here", Size.MEDIUM, "gordo", "break:cont.direction", "break:cont.jump", "break:comp.frame"), p("I love you", Size.MEDIUM, "trumpet", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("he leads them", Size.MEDIUM, "singer", "break:cont.direction", "break:cont.jump", "break:comp.frame"), p("make them proud", Size.CLOSE, "singer", "dominant", "break:cont.direction", "break:cont.jump"),
            p("si, maestro", Size.WIDE, "singer", "dominant", "break:act.speaker", "break:cont.direction", "break:cont.jump", "break:comp.frame"), p("the nod", Size.CLOSE, "singer", "break:cont.direction", "break:cont.jump"),
            p("his", Size.CLOSE, "singer", "dominant", "break:cont.direction", "break:cont.jump"), p("on his own", Size.MEDIUM, "singer", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("brass", Size.ANY, "trumpet", "dominant", "break:comp.frame", "break:cont.direction", "break:cont.jump"), p("all of it", Size.ESTABLISHING, "him", "dominant", "establishing", "break:comp.frame", "break:cont.direction", "break:cont.jump", "break:size.intent"), p("hey", Size.MEDIUM, "him", "break:cont.direction", "break:cont.jump"),
            p("up they come", Size.WIDE, "him", "dominant", "break:cont.direction", "break:cont.jump", "break:comp.frame"), p("to the middle", Size.FULL, "him", "establishing", "break:cont.direction", "break:cont.jump", "break:comp.frame"),
            p("and her", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:cont.jump"), p("the two of them dance", Size.MEDIUM, "him", "break:cont.direction", "break:cont.jump"),
            p("the spin", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:cont.jump"), p("a DANCE", Size.CLOSE, "him", "dominant", "break:cont.direction", "break:cont.jump"),
            p("all of them round him", Size.FULL, "him", "break:cont.direction", "break:cont.jump", "break:comp.frame", "break:edit.line_cut", "break:edit.length"), p("the dip", Size.MEDIUM, "him", "break:cont.direction", "break:cont.jump"),
            p("come on", Size.CLOSE, "him", "break:cont.direction"), p("the house", Size.FULL, "him", "dominant", "break:cam.speed", "break:cam.jerk", "break:comp.frame"), p("show me", Size.EXTREME, "him", "dominant", "break:cam.speed", "break:cam.jerk", "break:cont.direction"),
            // the stands' souls (Cinematic.soulsPicture)
            p("they look at each other", Size.MEDIUM, "fanW", "break:cont.direction", "break:cont.jump"),
            p("nowhere to go", Size.WIDE, "fanE", "break:cont.direction", "break:cont.jump", "break:sight.primary", "break:comp.frame", "break:comp.head"),
            p("the first of them", Size.MEDIUM, "fanE", "break:cont.direction", "break:cont.jump", "break:comp.frame", "break:comp.head", "break:sight.primary"),
            p("out of every row", Size.WIDE, "him", "dominant", "establishing", "break:cam.roll", "break:cam.jerk", "break:comp.frame", "break:cont.direction", "break:cont.jump"),
            p("along the front", Size.WIDE, "fanE", "break:cont.direction", "break:cont.jump", "break:cam.roll", "break:cam.turn", "break:cam.speed", "break:comp.frame", "break:comp.head", "break:sight.primary"),
            p("all of it", Size.ESTABLISHING, "him", "dominant", "establishing", "break:comp.frame", "break:size.intent", "break:cont.direction", "break:cont.jump"),
            p("what it does to him", Size.MEDIUM, "him", "dominant", "break:cam.roll", "break:cam.jerk", "break:comp.head", "break:comp.frame", "break:cont.direction", "break:cont.jump"),
            p("what is left", Size.MEDIUM, "fanE", "break:cont.direction", "break:cont.jump", "break:comp.frame", "break:comp.head", "break:sight.primary"),
            p("in him", Size.MEDIUM, "him", "dominant", "break:cont.direction", "break:cont.jump")),
            com.groid.papon.boss.GuardianCues.CUES, List.<Object[]>of(new Object[]{BossState.P4_HALFBAKED, "p4.flash", "him"}, new Object[]{BossState.P4_GOODTIME, "p4.erupt", "him"}), Set.of(BossState.P4_MUCHACHAS, BossState.P4_GOODTIME), Set.of("p4_dance", "p4_muchachas"));

    /** Scene 7 (Cinematic.deathShot, from panel 700). */
    static final Spec DEATH = new Spec("death", 700, List.of(
            p("the last blow", Size.FULL, "him", "establishing", "dutch"), p("flat on his back", Size.MEDIUM, "him"), p("the stands", Size.MEDIUM, "fan"), p("the band", Size.FULL, "band"),
            p("his face, from above", Size.CLOSE, "him"), p("no hand", Size.CLOSE, "him"), p("all of him", Size.FULL, "him", "dominant", "break:cont.direction"), p("the throne, upside down", Size.FULL, "throne", "dominant", "dutch"),
            p("not yet", Size.CLOSE, "him"), p("on one hand", Size.MEDIUM, "him"), p("the wrist", Size.CLOSE, "him"), p("down on his face", Size.MEDIUM, "him", "dominant"), p("his own eyes", Size.WIDE, "throne", "dominant", "dutch", "break:cam.inside", "break:sight.primary", "break:sight.others", "break:cut.jump", "break:cont.jump"), p("going over", Size.MEDIUM, "singer", "dutch", "break:cam.inside", "break:sight.primary", "break:sight.others", "break:cut.jump", "break:cont.jump"),
            p("caught", Size.MEDIUM, "him"), p("his hands", Size.MEDIUM, "singer"), p("somebody's steps", Size.MEDIUM, "him"), p("he looks up", Size.CLOSE, "him"), p("you, and not you", Size.MEDIUM, "you", "dominant", "break:cont.jump"),
            p("it's you", Size.MEDIUM, "him", "dutch"), p("it's YOU", Size.CLOSE, "him", "dominant"), p("jefe, what", Size.MEDIUM, "singer"), p("the warrior", Size.CLOSE, "him", "dominant"), p("the two of you", Size.FULL, "him"),
            p("centuries", Size.CLOSE, "him", "dominant"), p("the empty throne", Size.FULL, "throne"), p("my time", Size.CLOSE, "him"), p("they weep", Size.MEDIUM, "fan"), p("no guardian", Size.MEDIUM, "him"),
            p("day", Size.WIDE, "him", "dominant", "establishing", "break:cont.direction"), p("and night, over their heads", Size.WIDE, "him", "dominant", "dutch", "break:cont.jump"), p("it has begun", Size.CLOSE, "him"), p("down through it", Size.WIDE, "ouros", "break:sight.primary", "dominant", "break:cont.jump", "break:comp.frame", "break:size.intent"), p("the stands scream", Size.WIDE, "fan", "dutch", "break:cont.jump"),
            p("up beside them", Size.FULL, "band", "dutch", "break:cont.jump"), p("what is happening", Size.MEDIUM, "singer", "dutch", "break:cont.jump"), p("frost", Size.CLOSE, "throne", "break:cont.jump"), p("hurry", Size.CLOSE, "him", "dutch", "break:cont.jump"),
            p("the other one", Size.WIDE, "ouros", "dominant", "dutch", "break:cont.jump", "break:comp.frame", "break:size.intent"), p("all of it", Size.WIDE, "him", "dominant", "establishing", "break:cont.jump"), p("there", Size.MEDIUM, "him", "dominant", "break:cont.jump"), p("go", Size.FULL, "him", "break:cont.direction", "dominant", "dutch", "break:cont.jump"), p("the steps", Size.WIDE, "throne", "dominant", "break:cont.jump"),
            p("the first step", Size.FULL, "you", "dominant", "break:cont.jump"), p("they see you", Size.MEDIUM, "fan"), p("your face", Size.MEDIUM, "you"), p("a serpent", Size.WIDE, "ouros", "dominant", "break:cont.jump", "break:size.intent"),
            p("a heave", Size.MEDIUM, "him"), p("another", Size.MEDIUM, "him"), p("round to it", Size.FULL, "him", "dominant"), p("look, jefe", Size.MEDIUM, "him"), p("all the way up", Size.WIDE, "you", "dominant"),
            p("they go down", Size.FULL, "band"), p("the throne", Size.MEDIUM, "you", "dominant"), p("you sit", Size.MEDIUM, "you", "dominant"), p("nothing moves", Size.WIDE, "throne", "dominant"),
            p("the stands, stopped", Size.MEDIUM, "fan"), p("the band, stopped", Size.FULL, "band"), p("him, stopped", Size.CLOSE, "him"), p("one head", Size.FULL, "ouros", "dominant"), p("up", Size.WIDE, "ouros", "dominant", "break:cont.jump"),
            p("tighter", Size.WIDE, "ouros", "dominant", "break:cont.jump", "dutch"), p("past them", Size.WIDE, "throne", "dominant", "break:cont.jump"), p("the middle of it", Size.MEDIUM, "you", "dominant", "break:cont.jump"), p("down", Size.FULL, "ouros", "dominant", "break:cont.jump", "break:comp.frame"), p("the shockwave", Size.WIDE, "throne", "dominant", "break:cont.jump"), p("himself again", Size.CLOSE, "him"),
            p("over all of them", Size.WIDE, "him", "dominant"), p("all of them, themselves", Size.FULL, "fan", "dominant"), p("a morning", Size.WIDE, "him", "dominant"), p("the guardian", Size.FULL, "you", "dominant"), p("it suits you", Size.CLOSE, "him"),
            p("you, on it", Size.MEDIUM, "you"), p("play me something", Size.MEDIUM, "him"), p("round in front of him", Size.FULL, "him", "dominant", "establishing"), p("which one", Size.CLOSE, "singer"), p("you know the one", Size.CLOSE, "him"), p("he cannot", Size.CLOSE, "singer"),
            p("one voice", Size.MEDIUM, "fan"), p("the ones about him", Size.FULL, "fan"), p("all of them", Size.FULL, "fan", "dominant"), p("the whole house", Size.WIDE, "him", "dominant"), p("his arm", Size.MEDIUM, "him"), p("we'll be fine", Size.CLOSE, "him"),
            p("the twelve", Size.FULL, "band", "dominant"), p("hold it together", Size.MEDIUM, "singer"), p("they are mariachi", Size.FULL, "band"), p("he sings", Size.CLOSE, "singer", "dominant"), p("their hats", Size.FULL, "band"), p("one, two, three, four", Size.MEDIUM, "singer", "establishing"), p("they play", Size.FULL, "band"), p("over to him", Size.FULL, "singer"),
            p("he listens", Size.CLOSE, "him"), p("they cry", Size.MEDIUM, "fan"), p("hats", Size.FULL, "hats"), p("bare heads", Size.MEDIUM, "hats"), p("a flower", Size.CLOSE, "him", "break:comp.frame"), p("all there is", Size.WIDE, "him", "dominant"),
            p("amigo", Size.CLOSE, "him"), p("his blood, in flower", Size.CLOSE, "him", "dominant", "break:comp.frame"), p("up past you", Size.MEDIUM, "you", "dominant"), p("flowers", Size.FULL, "him", "dominant"), p("his face", Size.CLOSE, "him"),
            p("a man on his own", Size.MEDIUM, "singer"), p("past you", Size.FULL, "you"), p("the coupon", Size.CLOSE, "coupon", "dominant", "break:size.intent", "break:edit.length")),
            com.groid.papon.boss.DeathCues.CUES, List.<Object[]>of(new Object[]{BossState.P5_FALL, "end.land", "him"}, new Object[]{BossState.P5_THRONE, "end.pulse", "you"}), Set.of(BossState.P5_FAREWELL), Set.of());

    /** Scene 8 (Cinematic.openShot, from panel 279). */
    static final Spec OPEN = new Spec("open", 279, List.of(
            p("nobody", Size.WIDE, "you", "establishing", "dominant"), p("a petal", Size.CLOSE, "petal", "break:comp.frame", "break:comp.head"), p("a hat", Size.CLOSE, "him", "break:cont.jump", "break:comp.frame", "break:sight.primary", "break:sight.others", "break:edit.length"), p("there he is", Size.CLOSE, "him", "break:edit.thirty"),
            p("yours", Size.FULL, "him"), p("what it says", Size.CLOSE, "coupon", "break:comp.head", "break:comp.frame"), p("is real", Size.CLOSE, "him"), p("not looking", Size.MEDIUM, "him"),
            p("over to you", Size.MEDIUM, "him"), p("there it is", Size.CLOSE, "you"), p("and here he comes", Size.FULL, "small", "break:cont.jump", "break:comp.frame"), p("one more time", Size.MEDIUM, "small"),
            p("what that says", Size.CLOSE, "voucher", "break:comp.head", "break:comp.frame"), p("the word", Size.CLOSE, "him", "dominant"), p("the two of you", Size.MEDIUM, "small"), p("back it comes", Size.CLOSE, "him"),
            p("on the house", Size.FULL, "him", "dominant"), p("away", Size.WIDE, "him", "dominant")),
            com.groid.papon.boss.ShopCues.CUES, List.of(), Set.of(), Set.of());

    /** The knockdown (boss/SaltScene), on its own clock from its first state on. */
    static final Spec SALT = new Spec("salt", 300, List.of(
            p("the blow", Size.FULL, "him", "establishing", "dutch"), p("his own eyes", Size.CLOSE, "him", "break:comp.frame", "break:comp.head", "break:cam.speed", "break:cam.jerk", "break:sight.primary", "break:cont.direction", "break:cont.jump", "break:size.intent", "dutch"),
            p("you made me bleed", Size.CLOSE, "him"), p("up", Size.CLOSE, "him"), p("the apron", Size.MEDIUM, "him", "dominant"), p("his neck", Size.CLOSE, "him"), p("a little salt", Size.CLOSE, "him"), p("out of the sky", Size.FULL, "him", "dominant"),
            p("from up there", Size.MEDIUM, "him"), p("bliss", Size.CLOSE, "him"), p("the end of the shaker", Size.MEDIUM, "him", "dominant", "break:cam.jerk"), p("golden", Size.CLOSE, "him"), p("it goes", Size.CLOSE, "him"),
            p("the scream", Size.FULL, "him", "dominant", "dutch", "break:cam.speed", "break:cam.jerk", "break:cam.turn"), p("in", Size.MEDIUM, "him", "break:cam.speed", "break:cam.jerk", "break:comp.frame", "break:comp.head", "break:edit.length", "dutch")),
            Map.of(BossState.P2_KNEEL, com.groid.papon.boss.SaltCues.CUES), List.of(new Object[]{BossState.P2_KNEEL, "salt.bake", "him"}, new Object[]{BossState.P2_KNEEL, "salt.scream", "him"}), Set.of(), Set.of());

    /** The arrival, and a band asleep (boss/WakeScene). */
    static final Spec WAKE = new Spec("wake", 330, List.of(
            p("down into it", Size.FULL, "him", "establishing", "break:cam.speed", "break:cam.jerk", "break:comp.head", "break:comp.frame"), p("the sand", Size.FULL, "him", "dominant", "dutch", "break:cont.jump", "break:cam.turn"), p("welcome", Size.MEDIUM, "him"),
            p("mine", Size.WIDE, "him", "dominant", "break:cam.speed", "break:cam.jerk"), p("they are", Size.WIDE, "him", "break:sight.primary", "break:comp.frame", "break:comp.head", "break:cont.direction", "break:edit.length"), p("are you ready", Size.CLOSE, "him"),
            p("all of them", Size.FULL, "him", "dominant"), p("music", Size.CLOSE, "him"), p("asleep", Size.FULL, "singer", "dominant"), p("maestro", Size.CLOSE, "him"), p("the top row", Size.WIDE, "him", "dominant"), p("one moment", Size.CLOSE, "him"),
            p("over", Size.MEDIUM, "him"), p("from behind him", Size.MEDIUM, "him", "dominant"), p("over him", Size.CLOSE, "him", "break:comp.head"), p("bonk", Size.FULL, "singer", "dominant"), p("all at once", Size.MEDIUM, "singer"), p("wake up", Size.CLOSE, "him"),
            p("that house", Size.FULL, "him", "dominant"), p("ow", Size.CLOSE, "singer"), p("amigo", Size.CLOSE, "him"), p("hats", Size.CLOSE, "violin"), p("horns", Size.MEDIUM, "trumpet"), p("shades", Size.CLOSE, "singer"), p("he waits", Size.CLOSE, "him"),
            p("a snore", Size.MEDIUM, "gordo"), p("oh no", Size.CLOSE, "him", "break:cont.jump", "break:cam.turn", "break:cam.jerk"), p("you too", Size.FULL, "him"), p("the chair", Size.MEDIUM, "gordo", "dominant"), p("thirteen", Size.FULL, "singer", "dominant"), p("his back to them", Size.CLOSE, "him"),
            p("un dos", Size.CLOSE, "singer"), p("tres", Size.FULL, "singer", "break:edit.length"), p("cuatro", Size.CLOSE, "him")),
            Map.of(BossState.P2_ARRIVE, com.groid.papon.boss.WakeCues.CUES), List.of(new Object[]{BossState.P2_ARRIVE, "call.land", "him"}, new Object[]{BossState.P2_ARRIVE, "call.whack", "singer"}, new Object[]{BossState.P2_ARRIVE, "call.boot", "gordo"}), Set.of(), Set.of("listos", "despierten", "gordo"));

    static final Map<String, Spec> BY_NAME = Map.of("salt", SALT, "wake", WAKE, "god", GOD, "tale", TALE, "guardian", GUARDIAN, "death", DEATH, "open", OPEN);
}
