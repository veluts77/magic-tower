package tower.domain.state;

import org.junit.jupiter.api.Test;
import tower.domain.data.FloorDefinition;
import tower.domain.data.RoomDefinition;
import tower.domain.data.SaveData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tower.domain.data.ArtifactEffect.FIRE_PROTECTION;
import static tower.domain.data.SaveData.VERSION;
import static tower.domain.state.RoomState.LIT;

class SaveRoundTripTest {

    @Test
    void saveRestoresProgressAndRejectsABadVersion() {
        FloorDefinition floor = FloorDefinition.create("floor_01_dusty_archive", "Пыльный архив");
        floor.setRoomIds(List.of("entrance_hall", "map_hall"));
        GameState state = GameState.start(floor);
        state.player().learnSpell("spark");
        state.player().learnSpirit("seeker");
        state.player().equipArtifact("ring_of_quiet_flame", FIRE_PROTECTION);
        state.floorState().addMark("found_spark");
        state.enterRoom("map_hall");
        state.setObjectCondition("lantern", LIT);
        state.revealObject("rune");
        state.takeObject("page");
        state.summonSpirit("seeker");
        state.neutralizeCreature("ash_slug");
        state.markContainerOpened("old_chest");
        state.grantFlag("gatekeeper_key_found");

        SaveData saved = state.toSaveData();
        assertEquals(VERSION, saved.version);
        assertTrue(saved.savedAt > 0L);
        assertEquals("floor_01_dusty_archive", saved.floorId);
        assertEquals("map_hall", saved.roomId);
        assertTrue(saved.visitedRoomIds.containsAll(List.of("entrance_hall", "map_hall")));
        assertEquals(List.of("spark"), saved.knownSpellIds);
        assertEquals(List.of("seeker"), saved.knownSpiritIds);
        assertEquals("ring_of_quiet_flame", saved.equippedArtifacts.get(0).id);
        assertEquals(FIRE_PROTECTION.name(), saved.equippedArtifacts.get(0).effect);
        assertEquals(List.of("found_spark"), saved.masteryMarkIds);
        assertEquals(List.of("gatekeeper_key_found"), saved.flags);
        SaveData.RoomProgress room = saved.rooms.get(0);
        assertEquals("map_hall", room.roomId);
        assertTrue(room.neutralizedCreatureIds.contains("ash_slug"));
        assertTrue(room.revealedObjectIds.contains("rune"));
        assertTrue(room.openedContainerIds.contains("old_chest"));
        assertTrue(room.takenObjectIds.contains("page"));
        assertTrue(room.summonedSpiritIds.contains("seeker"));
        assertEquals("lantern", room.objectConditions.get(0).objectId);
        assertEquals(LIT, room.objectConditions.get(0).condition);

        FloorDefinition other = FloorDefinition.create("floor_02", "Следующий");
        other.setRoomIds(List.of("empty_landing"));
        GameState restored = GameState.start(other);
        restored.player().learnSpell("temporary");
        restored.grantFlag("temporary_flag");
        restored.restore(saved);

        assertEquals("floor_01_dusty_archive", restored.currentFloorId());
        assertEquals("map_hall", restored.currentRoomId());
        assertFalse(restored.player().knowsSpell("temporary"));
        assertTrue(restored.player().knowsSpell("spark"));
        assertTrue(restored.player().knowsSpirit("seeker"));
        assertEquals(FIRE_PROTECTION, restored.player().effectOf("ring_of_quiet_flame"));
        assertTrue(restored.floorState().hasMark("found_spark"));
        assertFalse(restored.hasFlag("temporary_flag"));
        assertTrue(restored.hasFlag("gatekeeper_key_found"));
        assertEquals(LIT, restored.objectCondition("lantern"));
        assertTrue(restored.spiritSummoned("seeker"));
        assertTrue(restored.objectTaken("page"));
        assertTrue(restored.creatureNeutralized("ash_slug"));
        RoomDefinition hidden = RoomDefinition.create("map_hall", "Зал карт", "");
        hidden.setHiddenObjects(List.of("rune"));
        assertTrue(restored.isObjectVisible(hidden, "rune"));
        assertTrue(restored.toSaveData().rooms.stream().anyMatch(progress ->
                "map_hall".equals(progress.roomId) && progress.openedContainerIds.contains("old_chest")));

        saved.version = 2;
        GameState untouched = GameState.start(floor);
        untouched.player().learnSpell("spark");
        assertThrows(IllegalArgumentException.class, () -> untouched.restore(saved));
        assertEquals("entrance_hall", untouched.currentRoomId());
        assertTrue(untouched.player().knowsSpell("spark"));
        assertEquals(0, untouched.floorState().earnedCount());
    }
}
