package com.groid.papon.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.groid.papon.PaponMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * A feathered serpent's head or body segment (tools/gen_serpents.py: Dungeon Now Loading's Fairkeeper models as vanilla
 * parts, assets/papon/serpent/&lt;kind&gt;_&lt;part&gt;.json), built into ModelParts exactly as the parts are written, and every
 * part findable by name.
 */
public final class SerpentModel {
    public final ModelPart root;
    private final Map<String, ModelPart> parts = new HashMap<>();
    private static final Map<String, SerpentModel> CACHE = new HashMap<>();

    private SerpentModel(JsonObject j) {
        MeshDefinition mesh = new MeshDefinition();
        Map<String, PartDefinition> defs = new HashMap<>();
        Map<String, String> parentOf = new HashMap<>();
        JsonObject ps = j.getAsJsonObject("parts");
        for (Map.Entry<String, JsonElement> e : ps.entrySet()) {
            JsonObject p = e.getValue().getAsJsonObject();
            String parent = p.get("parent").isJsonNull() ? null : p.get("parent").getAsString();
            PartDefinition into = parent == null ? mesh.getRoot() : defs.get(parent);
            if (into == null) continue;
            CubeListBuilder b = CubeListBuilder.create();
            for (JsonElement ce : p.getAsJsonArray("cubes")) {
                JsonObject c = ce.getAsJsonObject();
                JsonArray uv = c.getAsJsonArray("uv"), box = c.getAsJsonArray("box");
                b.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(c.get("mirror").getAsBoolean())
                        .addBox(box.get(0).getAsFloat(), box.get(1).getAsFloat(), box.get(2).getAsFloat(),
                                box.get(3).getAsFloat(), box.get(4).getAsFloat(), box.get(5).getAsFloat(),
                                new CubeDeformation(c.get("grow").getAsFloat()));
            }
            JsonArray pose = p.getAsJsonArray("pose");
            defs.put(e.getKey(), into.addOrReplaceChild(e.getKey(), b, PartPose.offsetAndRotation(pose.get(0).getAsFloat(),
                    pose.get(1).getAsFloat(), pose.get(2).getAsFloat(), pose.get(3).getAsFloat(), pose.get(4).getAsFloat(),
                    pose.get(5).getAsFloat())));
            parentOf.put(e.getKey(), parent);
        }
        JsonArray tex = j.getAsJsonArray("texture");
        root = LayerDefinition.create(mesh, tex.get(0).getAsInt(), tex.get(1).getAsInt()).bakeRoot();
        // find every part by name, walking down from the root by the parent chain
        for (String name : defs.keySet()) {
            java.util.ArrayDeque<String> chain = new java.util.ArrayDeque<>();
            for (String n = name; n != null; n = parentOf.get(n)) chain.push(n);
            ModelPart at = root;
            for (String n : chain) at = at.getChild(n);
            parts.put(name, at);
        }
    }

    public static SerpentModel get(String name) {
        return CACHE.computeIfAbsent(name, n -> {
            try (var in = Minecraft.getInstance().getResourceManager().open(PaponMod.id("serpent/" + n + ".json"))) {
                return new SerpentModel(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (Exception ex) {
                PaponMod.LOG.warn("[serpent] could not read serpent/{}.json", n, ex);
                return null;
            }
        });
    }

    @org.jetbrains.annotations.Nullable
    public ModelPart part(String name) { return parts.get(name); }

    public java.util.Set<String> names() { return parts.keySet(); }

    /** The lower jaw's drop, the upper's lift, and the wedges of skin at each corner (tools/serpent_mouth.py has the same sums: DROP, LIFT, SKINS). */
    private static final float DROP = 0.62F, LIFT = 0.26F;
    private static final int SKINS = 4;

    /** A head's mouth open {@code k} (0..1): both jaws about the one hinge (where the lower hangs), the skin at the corners fanned between them, the tongue out of the throat as it opens. */
    public void gape(float k, float time) {
        ModelPart low = part("lower_jaw"), up = part("upper_jaw");
        if (low == null || up == null) return;
        low.resetPose();
        low.xRot += DROP * k;
        up.resetPose();
        float a = -LIFT * k, y = up.y - low.y, z = up.z - low.z, c = net.minecraft.util.Mth.cos(a), s = net.minecraft.util.Mth.sin(a);
        up.y = low.y + y * c - z * s;
        up.z = low.z + y * s + z * c;
        up.xRot += a;
        for (int i = 0; i < SKINS; i++) for (String side : new String[]{"a", "b"}) {
            ModelPart p = part("cheek_" + side + "_" + i);
            if (p != null) p.xRot = a + (DROP + LIFT) * k * i / SKINS;
        }
        ModelPart t0 = part("lick_0"), t1 = part("lick_1"), t2 = part("lick_2");
        if (t0 == null || t1 == null || t2 == null) return;
        float out = net.minecraft.util.Mth.clamp((k - 0.1F) / 0.6F, 0, 1);
        t0.resetPose();
        t0.z += 17 * (1 - out);
        t0.xRot = -0.16F * out + 0.03F * net.minecraft.util.Mth.sin(time * 0.5F);
        t0.yRot = 0.05F * net.minecraft.util.Mth.sin(time * 0.31F);
        t1.xRot = out * (-0.16F + 0.10F * net.minecraft.util.Mth.sin(time * 0.5F - 0.9F));
        t1.yRot = out * 0.10F * net.minecraft.util.Mth.sin(time * 0.31F - 0.6F);
        t2.xRot = out * (0.26F + 0.16F * net.minecraft.util.Mth.sin(time * 0.5F - 1.8F));
        t2.yRot = out * 0.14F * net.minecraft.util.Mth.sin(time * 0.31F - 1.2F);
    }
}
