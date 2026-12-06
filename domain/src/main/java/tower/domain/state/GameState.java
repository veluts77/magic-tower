package tower.domain.state;

import tower.domain.data.ArtifactEffect;
import tower.domain.data.FloorDefinition;
import tower.domain.data.ObjectDefinition;
import tower.domain.data.RoomDefinition;
import tower.domain.data.SaveData;

import static tower.domain.data.SaveData.VERSION;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GameState {

    private String floorId = "";
    private String currentRoomId;
    private String selectedObjectId;
    private final PlayerState player = new PlayerState();
    private FloorState floorState = new FloorState();
    private final Map<String, RoomState> roomStates = new LinkedHashMap<>();
    private final Set<String> visitedRoomIds = new LinkedHashSet<>();
    private final Set<String> flags = new LinkedHashSet<>();

    private GameState() {
    }

    public static GameState start(FloorDefinition floor) {
        var state = new GameState();
        state.enterFloor(floor);
        return state;
    }

    public void enterFloor(FloorDefinition floor) {
        if (floor == null) {
            throw new IllegalArgumentException("Floor is missing");
        }
        if (floor.id() == null || floor.id().isBlank()) {
            throw new IllegalArgumentException("Floor id is missing");
        }
        if (floor.getRoomIds() == null || floor.getRoomIds().isEmpty()) {
            throw new IllegalArgumentException("Floor has no rooms");
        }
        String startingRoomId = floor.getRoomIds().get(0);
        if (startingRoomId == null || startingRoomId.isBlank()) {
            throw new IllegalArgumentException("Starting room is missing");
        }
        floorId = floor.id();
        currentRoomId = startingRoomId;
        selectedObjectId = null;
        floorState = new FloorState();
        roomStates.clear();
        visitedRoomIds.clear();
        flags.clear();
        visitedRoomIds.add(startingRoomId);
    }

    public String currentFloorId() {
        return floorId;
    }

    public String currentRoomId() {
        return currentRoomId;
    }

    public Set<String> visitedRoomIds() {
        return Collections.unmodifiableSet(visitedRoomIds);
    }

    public String selectedObjectId() {
        return selectedObjectId;
    }

    public void selectObject(String objectId) {
        if (objectId == null || objectId.isBlank()) {
            throw new IllegalArgumentException("Object id is missing");
        }
        selectedObjectId = objectId;
    }

    public void clearSelection() {
        selectedObjectId = null;
    }

    public PlayerState player() {
        return player;
    }

    public FloorState floorState() {
        return floorState;
    }

    public String objectCondition(String objectId) {
        return roomState(currentRoomId).objectCondition(objectId);
    }

    public void setObjectCondition(String objectId, String condition) {
        roomState(currentRoomId).setObjectCondition(objectId, condition);
    }

    public boolean spiritSummoned(String spiritId) {
        return roomState(currentRoomId).spiritSummoned(spiritId);
    }

    public void summonSpirit(String spiritId) {
        roomState(currentRoomId).markSpiritSummoned(spiritId);
    }

    public void revealObject(String objectId) {
        roomState(currentRoomId).revealObject(objectId);
    }

    public boolean isObjectVisible(RoomDefinition room, String objectId) {
        if (room == null || objectId == null || objectId.isBlank()) {
            return false;
        }
        if (roomState(room.id()).objectTaken(objectId)) {
            return false;
        }
        if (!room.hides(objectId)) {
            return true;
        }
        return roomState(room.id()).objectRevealed(objectId);
    }

    public boolean objectTaken(String objectId) {
        return roomState(currentRoomId).objectTaken(objectId);
    }

    public void takeObject(String objectId) {
        roomState(currentRoomId).markObjectTaken(objectId);
    }

    public boolean hasFlag(String flagId) {
        return flagId != null && flags.contains(flagId);
    }

    public void grantFlag(String flagId) {
        if (flagId == null || flagId.isBlank()) {
            throw new IllegalArgumentException("Flag id is missing");
        }
        flags.add(flagId);
    }

    public boolean creatureNeutralized(String creatureId) {
        return roomState(currentRoomId).creatureNeutralized(creatureId);
    }

    public void neutralizeCreature(String creatureId) {
        roomState(currentRoomId).neutralizeCreature(creatureId);
    }

    public List<ObjectDefinition> visibleObjects(RoomDefinition room) {
        if (room == null || room.getObjects() == null) {
            return List.of();
        }
        var visible = new ArrayList<ObjectDefinition>();
        for (ObjectDefinition object : room.getObjects()) {
            if (object != null && isObjectVisible(room, object.id())) {
                visible.add(object);
            }
        }
        return List.copyOf(visible);
    }

    private RoomState roomState(String roomId) {
        String key = roomId == null ? "" : roomId;
        return roomStates.computeIfAbsent(key, ignored -> new RoomState());
    }

    public void enterRoom(String roomId) {
        if (roomId == null || roomId.isBlank()) {
            throw new IllegalArgumentException("Room id is missing");
        }
        currentRoomId = roomId;
        visitedRoomIds.add(roomId);
    }

    public void markContainerOpened(String objectId) {
        roomState(currentRoomId).markContainerOpened(objectId);
    }

    public SaveData toSaveData() {
        var data = new SaveData();
        data.version = VERSION;
        data.savedAt = System.currentTimeMillis();
        data.floorId = floorId;
        data.roomId = currentRoomId;
        data.visitedRoomIds.addAll(visitedRoomIds);
        data.knownSpellIds.addAll(player.knownSpellIds());
        data.knownSpiritIds.addAll(player.knownSpiritIds());
        for (String artifactId : player.equippedArtifactIds()) {
            var equipped = new SaveData.EquippedArtifact();
            equipped.id = artifactId;
            ArtifactEffect effect = player.effectOf(artifactId);
            equipped.effect = effect == null ? "" : effect.name();
            data.equippedArtifacts.add(equipped);
        }
        data.masteryMarkIds.addAll(floorState.earnedMarkIds());
        data.flags.addAll(flags);
        for (var entry : roomStates.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                continue;
            }
            data.rooms.add(roomProgress(entry.getKey(), entry.getValue()));
        }
        return data;
    }

    public void restore(SaveData data) {
        checkSave(data);
        floorId = data.floorId;
        currentRoomId = data.roomId;
        selectedObjectId = null;
        player.clear();
        floorState = new FloorState();
        roomStates.clear();
        visitedRoomIds.clear();
        flags.clear();
        visitedRoomIds.addAll(list(data.visitedRoomIds));
        visitedRoomIds.add(currentRoomId);
        for (String spellId : list(data.knownSpellIds)) {
            player.learnSpell(spellId);
        }
        for (String spiritId : list(data.knownSpiritIds)) {
            player.learnSpirit(spiritId);
        }
        for (SaveData.EquippedArtifact artifact : list(data.equippedArtifacts)) {
            if (!player.equipArtifact(artifact.id, ArtifactEffect.valueOf(artifact.effect))) {
                throw new IllegalArgumentException("Save has too many artifacts");
            }
        }
        for (String markId : list(data.masteryMarkIds)) {
            floorState.addMark(markId);
        }
        for (String flagId : list(data.flags)) {
            grantFlag(flagId);
        }
        for (SaveData.RoomProgress progress : list(data.rooms)) {
            applyRoom(progress);
        }
    }

    public static void checkSave(SaveData data) {
        if (data == null) {
            throw new IllegalArgumentException("Save is missing");
        }
        if (data.version != VERSION) {
            throw new IllegalArgumentException("Unsupported save version: " + data.version);
        }
        if (blank(data.floorId) || blank(data.roomId)) {
            throw new IllegalArgumentException("Save is missing the current place");
        }
        requireText(data.visitedRoomIds);
        requireText(data.knownSpellIds);
        requireText(data.knownSpiritIds);
        requireText(data.masteryMarkIds);
        requireText(data.flags);
        requireArtifacts(data.equippedArtifacts);
        requireRooms(data.rooms);
    }

    private void applyRoom(SaveData.RoomProgress progress) {
        RoomState room = roomState(progress.roomId);
        for (String creatureId : list(progress.neutralizedCreatureIds)) {
            room.neutralizeCreature(creatureId);
        }
        for (String objectId : list(progress.revealedObjectIds)) {
            room.revealObject(objectId);
        }
        for (String objectId : list(progress.openedContainerIds)) {
            room.markContainerOpened(objectId);
        }
        for (String objectId : list(progress.takenObjectIds)) {
            room.markObjectTaken(objectId);
        }
        for (String spiritId : list(progress.summonedSpiritIds)) {
            room.markSpiritSummoned(spiritId);
        }
        for (SaveData.ObjectCondition condition : list(progress.objectConditions)) {
            room.setObjectCondition(condition.objectId, condition.condition);
        }
    }

    private static SaveData.RoomProgress roomProgress(String roomId, RoomState room) {
        var progress = new SaveData.RoomProgress();
        progress.roomId = roomId;
        progress.neutralizedCreatureIds.addAll(room.neutralizedCreatureIds());
        progress.revealedObjectIds.addAll(room.revealedObjectIds());
        progress.openedContainerIds.addAll(room.openedContainerIds());
        progress.takenObjectIds.addAll(room.takenObjectIds());
        progress.summonedSpiritIds.addAll(room.summonedSpiritIds());
        for (var condition : room.objectConditions().entrySet()) {
            var saved = new SaveData.ObjectCondition();
            saved.objectId = condition.getKey();
            saved.condition = condition.getValue();
            progress.objectConditions.add(saved);
        }
        return progress;
    }

    private static void requireRooms(List<SaveData.RoomProgress> rooms) {
        if (rooms == null) {
            return;
        }
        for (SaveData.RoomProgress room : rooms) {
            if (room == null || blank(room.roomId)) {
                throw new IllegalArgumentException("Save has an incomplete room");
            }
            requireText(room.neutralizedCreatureIds);
            requireText(room.revealedObjectIds);
            requireText(room.openedContainerIds);
            requireText(room.takenObjectIds);
            requireText(room.summonedSpiritIds);
            if (room.objectConditions == null) {
                continue;
            }
            for (SaveData.ObjectCondition condition : room.objectConditions) {
                if (condition == null || blank(condition.objectId) || blank(condition.condition)) {
                    throw new IllegalArgumentException("Save has an incomplete object condition");
                }
            }
        }
    }

    private static void requireArtifacts(List<SaveData.EquippedArtifact> artifacts) {
        if (artifacts == null) {
            return;
        }
        if (artifacts.size() > PlayerState.EQUIPMENT_SLOTS) {
            throw new IllegalArgumentException("Save has too many artifacts");
        }
        var seen = new LinkedHashSet<String>();
        for (SaveData.EquippedArtifact artifact : artifacts) {
            if (artifact == null || blank(artifact.id) || blank(artifact.effect)) {
                throw new IllegalArgumentException("Save has an incomplete artifact");
            }
            if (!seen.add(artifact.id)) {
                throw new IllegalArgumentException("Save repeats an artifact");
            }
            try {
                ArtifactEffect.valueOf(artifact.effect);
            } catch (IllegalArgumentException ignored) {
                throw new IllegalArgumentException("Save has an unknown artifact effect");
            }
        }
    }

    private static void requireText(List<String> values) {
        if (values == null) {
            return;
        }
        for (String value : values) {
            if (blank(value)) {
                throw new IllegalArgumentException("Save has an empty id");
            }
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static <T> List<T> list(List<T> values) {
        return values == null ? List.of() : values;
    }
}
