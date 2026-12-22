package com.firstbober.larpcraft.creative;

import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.core.GameMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreativeRulesTest {
    private final Abilities abilities = Abilities.TYPE.factory().get();

    @Test
    void creativeGrantsFlightInstantBuildingAndInvulnerability() {
        CreativeRules.abilities(GameMode.CREATIVE, abilities);
        assertEquals(GameMode.CREATIVE, abilities.gameMode());
        assertTrue(abilities.mayFly());
        assertTrue(abilities.instabuild());
        assertTrue(abilities.invulnerable());
        assertTrue(abilities.mayBuild());
        assertFalse(abilities.flying());
    }

    @Test
    void survivalClearsEveryPrivilegeAndEndsFlight() {
        CreativeRules.abilities(GameMode.CREATIVE, abilities);
        abilities.setFlying(true);
        CreativeRules.abilities(GameMode.SURVIVAL, abilities);
        assertEquals(GameMode.SURVIVAL, abilities.gameMode());
        assertFalse(abilities.mayFly());
        assertFalse(abilities.instabuild());
        assertFalse(abilities.invulnerable());
        assertFalse(abilities.flying());
        assertTrue(abilities.mayBuild());
    }

    @Test
    void switchingToCreativeDoesNotStartFlight() {
        CreativeRules.abilities(GameMode.SURVIVAL, abilities);
        abilities.setFlying(true);
        CreativeRules.abilities(GameMode.CREATIVE, abilities);
        assertFalse(abilities.flying());
    }

    @Test
    void modeNamesIdsAndShortFormsParseInAnyCase() {
        assertEquals(GameMode.SURVIVAL, CreativeRules.parse("survival"));
        assertEquals(GameMode.SURVIVAL, CreativeRules.parse("S"));
        assertEquals(GameMode.SURVIVAL, CreativeRules.parse("0"));
        assertEquals(GameMode.CREATIVE, CreativeRules.parse("Creative"));
        assertEquals(GameMode.CREATIVE, CreativeRules.parse("c"));
        assertEquals(GameMode.CREATIVE, CreativeRules.parse("1"));
    }

    @Test
    void adventureSpectatorAndUnknownNamesAreRejected() {
        assertNull(CreativeRules.parse("adventure"));
        assertNull(CreativeRules.parse("spectator"));
        assertNull(CreativeRules.parse("2"));
        assertNull(CreativeRules.parse("3"));
        assertNull(CreativeRules.parse("hardcore"));
        assertNull(CreativeRules.parse(""));
        assertNull(CreativeRules.parse(null));
    }

    @Test
    void constantsMatch26_4_1() {
        assertEquals(5.0, CreativeRules.CREATIVE_REACH);
        assertEquals(7, CreativeRules.FLIGHT_TOGGLE_WINDOW);
        assertEquals(0.15F, CreativeRules.FLIGHT_VERTICAL_INPUT, 1.0e-7F);
    }
}
