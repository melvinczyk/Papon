package com.groid.papon.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.boss.SkySerpentEntity;
import com.groid.papon.client.SerpentModel;
import com.groid.papon.client.SkySerpentRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

/** His serpents laid along any line, for a storyboard (tools/death_board.py): [{name, kind, scale, jaw, line: [[x, y, z], a block apart, from the snout]}] in, their corners out. */
final class BoardSnakes {
    private BoardSnakes() {}

    private static Vec3 on(JsonArray line, double u) {
        int i = (int) Math.min(Math.max(0, u), line.size() - 2);
        return at(line.get(i)).lerp(at(line.get(i + 1)), u - i);
    }

    private static Vec3 at(JsonElement p) { JsonArray a = p.getAsJsonArray(); return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()); }

    public static void main(String[] args) throws Exception {
        FightSets.boot();
        Method place = SkySerpentRenderer.class.getDeclaredMethod("place", PoseStack.class, Vec3.class, Vec3.class, Runnable.class);
        place.setAccessible(true);
        JsonObject out = new JsonObject();
        long[] at = {0};
        try (var file = Files.newOutputStream(Path.of(args[1] + ".bin"))) {
            for (JsonElement e : JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                String key = o.get("name").getAsString(), kind = o.get("kind").getAsString();
                float k = o.get("scale").getAsFloat(), scale = (float) SkySerpentEntity.SCALE * k;
                JsonArray line = o.getAsJsonArray("line");
                SerpentModel head = Dead.model(kind + "_head"), body = Dead.model(kind + "_body");
                Dead.Corners h = new Dead.Corners(), b = new Dead.Corners();
                PoseStack pose = new PoseStack();
                head.gape(o.get("jaw").getAsFloat(), 7);
                place.invoke(null, pose, on(line, 0), on(line, SkySerpentEntity.HEAD * k), (Runnable) () -> Dead.part(pose, head.root, h, scale));
                ModelPart main = body.part("body"), tail = body.part("tail"), collar = body.part("collar");
                for (int i = 0; i <= SkySerpentEntity.SEGMENTS; i++) {
                    double u = (SkySerpentEntity.HEAD + i * SkySerpentEntity.SEGMENT) * k;
                    boolean last = i == SkySerpentEntity.SEGMENTS;
                    if (main != null) main.visible = !last;
                    if (tail != null) tail.visible = last;
                    if (collar != null) collar.visible = !last && i % 4 == 0;
                    place.invoke(null, pose, on(line, u), on(line, u + SkySerpentEntity.SEGMENT * k), (Runnable) () -> Dead.part(pose, body.root, b, scale));
                }
                JsonArray both = out.has(key) ? out.getAsJsonArray(key) : new JsonArray();
                for (Dead.Corners c : new Dead.Corners[]{h, b}) {
                    JsonArray q = new JsonArray();
                    q.add("serpent_" + kind + (c == h ? "_head" : "_body"));
                    q.add(at[0]);
                    q.add(c.n / 4);
                    both.add(q);
                    Dead.write(c, file, at);
                }
                out.add(key, both);
            }
        }
        Files.writeString(Path.of(args[1] + ".json"), out.toString());
        System.exit(0);
    }
}
