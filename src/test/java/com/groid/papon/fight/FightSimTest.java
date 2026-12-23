package com.groid.papon.fight;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.groid.cine.sim.Simulator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Every scene of the fight through the simulator (its own class: JUnit makes one of these itself, and a FightSim is one scene). */
class FightSimTest {
    @TestFactory
    Collection<DynamicTest> critic() {
        List<DynamicTest> l = new ArrayList<>();
        for (String s : FightSim.SCENES.keySet()) l.add(DynamicTest.dynamicTest(s, () -> {
            Simulator.Result r = FightSim.run(s);
            assertTrue(r.passes(), r.report());
        }));
        return l;
    }
}
