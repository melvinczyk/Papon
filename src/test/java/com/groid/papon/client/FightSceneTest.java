package com.groid.papon.client;

import com.groid.cine.client.Shot;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The engine's camera, given {@link FightScene#seen}, stands and looks as the old marker camera did: the engine turns a shot into angles as below (CineCamera.place). */
class FightSceneTest {
    @Test
    void theSamePicture() {
        Random r = new Random(7);
        double worst = 0;
        for (int i = 0; i < 200_000; i++) {
            Vec3 eye = new Vec3((r.nextDouble() - 0.5) * 60_000, r.nextDouble() * 320, (r.nextDouble() - 0.5) * 60_000);
            float yaw = (r.nextFloat() - 0.5F) * 1440, pitch = i % 10 == 0 ? (r.nextBoolean() ? 90 : -90) : (r.nextFloat() - 0.5F) * 179.9F;
            Shot s = FightScene.seen(eye, yaw, pitch, 42, 3);
            assertTrue(s.free() && s.exact());
            assertEquals(eye, s.eye());
            Vec3 d = s.lookAt().subtract(s.eye());
            float y = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90F;
            float p = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
            // how far apart the two pictures are: the angle between them, and at the poles how far one is turned
            double turn = Math.abs(Mth.wrapDegrees(y - yaw));
            worst = Math.max(worst, Math.max(Math.abs(p - pitch), turn));
        }
        System.out.printf("[fight] the engine's picture is at most %.4f degrees off the marker's%n", worst);
        assertTrue(worst < 0.02, "off by " + worst);
    }
}
