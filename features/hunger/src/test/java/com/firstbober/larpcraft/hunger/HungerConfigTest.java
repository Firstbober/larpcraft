package com.firstbober.larpcraft.hunger;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HungerConfigTest {
    @Test
    void settingsClampEveryNumericValueToItsMinimum() {
        HungerConfig config = new HungerConfig();
        config.root.drain.exhaustionMultiplier = -1.0F;
        config.root.regeneration.regenMinFood = -1;
        config.root.regeneration.regenTicks = 0;
        config.root.regeneration.fastRegenMinFood = -1;
        config.root.regeneration.fastRegenTicks = 0;
        config.root.starvation.starvationTicks = 0;
        config.root.starvation.starvationMinHealth = -2;
        config.root.eating.eatTicks = 0;

        assertEquals(new HungerSettings(0.0F, true, 0, 1, true, 0, 1, true, 1, -1, 1), HungerConfig.settings());
    }

    @Test
    void settingsClampEveryNumericValueToItsMaximum() {
        HungerConfig config = new HungerConfig();
        config.root.drain.exhaustionMultiplier = 101.0F;
        config.root.regeneration.regenMinFood = 21;
        config.root.regeneration.regenTicks = 72001;
        config.root.regeneration.fastRegenMinFood = 21;
        config.root.regeneration.fastRegenTicks = 72001;
        config.root.starvation.starvationTicks = 72001;
        config.root.starvation.starvationMinHealth = 21;
        config.root.eating.eatTicks = 72001;

        assertEquals(new HungerSettings(100.0F, true, 20, 72000, true, 20, 72000, true, 72000, 20, 72000),
            HungerConfig.settings());
    }
}
