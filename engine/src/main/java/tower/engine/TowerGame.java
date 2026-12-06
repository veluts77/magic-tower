package tower.engine;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import tower.domain.data.ArtifactDefinition;
import tower.domain.data.CreatureDefinition;
import tower.domain.data.FloorDefinition;
import tower.domain.data.RoomDefinition;
import tower.domain.data.RoomExit;
import tower.domain.data.SaveData;
import tower.domain.data.SpellDefinition;
import tower.domain.data.SpiritDefinition;
import tower.domain.service.SaveService;
import tower.domain.state.GameState;
import tower.engine.data.JsonDataLoader;
import tower.engine.save.GdxSaveService;
import tower.engine.screen.GameScreen;
import tower.engine.screen.StartChoiceScreen;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.badlogic.gdx.Input.Keys.ESCAPE;

public class TowerGame extends Game {

    private static final String STARTING_FLOOR = "floor_01_dusty_archive";

    private final String debugRoomId;
    private final Map<String, FloorDefinition> floors = new LinkedHashMap<>();
    private final Map<String, List<RoomDefinition>> roomsByFloor = new LinkedHashMap<>();
    private List<SpellDefinition> spells = List.of();
    private List<SpiritDefinition> spirits = List.of();
    private List<ArtifactDefinition> artifacts = List.of();
    private List<CreatureDefinition> creatures = List.of();
    private SaveService saves;
    private SaveData pendingSave;
    private GameState state;
    private boolean persistProgress;
    private String trackedFloorId = "";
    private String trackedRoomId = "";

    public TowerGame() {
        this(null);
    }

    public TowerGame(String debugRoomId) {
        this.debugRoomId = debugRoomId;
    }

    @Override
    public void create() {
        saves = new GdxSaveService();
        var loader = new JsonDataLoader();
        loadFloors(loader, STARTING_FLOOR, floors, roomsByFloor);
        FloorDefinition floor = floors.get(STARTING_FLOOR);
        spells = loader.loadSpells();
        spirits = loader.loadSpirits();
        artifacts = loader.loadArtifacts();
        creatures = loader.loadCreatures();
        Gdx.app.log(
                "TowerGame",
                "Loaded floor: " + floor.displayName()
                        + ", rooms: " + floor.roomCount()
                        + ", marks: " + floor.markCount()
                        + ", spells: " + spells.size()
                        + ", spirits: " + spirits.size()
                        + ", artifacts: " + artifacts.size()
                        + ", creatures: " + creatures.size());
        if (debugRoomRequested() && findFloorId(roomsByFloor, debugRoomId) != null) {
            var debugState = fresh(floor);
            applyDebugStartRoom(debugState, floors, roomsByFloor);
            showGame(debugState, false);
            return;
        }
        if (debugRoomRequested()) {
            Gdx.app.log(
                    "TowerGame",
                    "WARNING: room not found: " + debugRoomId + "; starting in the default room");
        }
        try {
            openSavedOrNew(floor);
        } catch (RuntimeException ex) {
            Gdx.app.log("TowerGame", "WARNING: save could not be used: " + ex.getMessage());
            showGame(fresh(floor), true);
        }
    }

    @Override
    public void render() {
        if (Gdx.input.isKeyJustPressed(ESCAPE)) {
            if (getScreen() instanceof GameScreen game && game.closeMenuIfOpen()) {
                super.render();
                trackAndSave();
                return;
            }
            persist();
            Gdx.app.exit();
            return;
        }
        super.render();
        trackAndSave();
    }

    @Override
    public void dispose() {
        persist();
        Screen current = getScreen();
        super.dispose();
        if (current != null) {
            current.dispose();
        }
    }

    private void openSavedOrNew(FloorDefinition floor) {
        SaveData loaded = readSave();
        if (loaded == null) {
            showGame(fresh(floor), true);
            return;
        }
        pendingSave = loaded;
        replaceScreen(new StartChoiceScreen(this::continueSaved, this::startNew));
    }

    private SaveData readSave() {
        if (saves == null || !saves.exists()) {
            return null;
        }
        SaveData loaded = saves.load();
        if (loaded == null || !acceptable(loaded)) {
            return null;
        }
        return loaded;
    }

    private boolean acceptable(SaveData data) {
        try {
            GameState.checkSave(data);
        } catch (RuntimeException ex) {
            Gdx.app.log("TowerGame", "WARNING: " + ex.getMessage());
            return false;
        }
        if (roomOnFloor(data.floorId, data.roomId)) {
            return true;
        }
        Gdx.app.log(
                "TowerGame",
                "WARNING: saved room was not found: " + data.floorId + " / " + data.roomId);
        return false;
    }

    private boolean roomOnFloor(String floorId, String roomId) {
        List<RoomDefinition> rooms = roomsByFloor.get(floorId);
        if (rooms == null) {
            return false;
        }
        for (RoomDefinition room : rooms) {
            if (room != null && room.sameId(roomId)) {
                return true;
            }
        }
        return false;
    }

    private void continueSaved() {
        SaveData loaded = pendingSave;
        pendingSave = null;
        FloorDefinition floor = loaded == null ? null : floors.get(loaded.floorId);
        if (floor != null) {
            var restored = GameState.start(floor);
            try {
                restored.restore(loaded);
                showGame(restored, true);
                return;
            } catch (RuntimeException ex) {
                Gdx.app.log("TowerGame", "WARNING: save could not be restored: " + ex.getMessage());
            }
        } else {
            Gdx.app.log("TowerGame", "WARNING: save could not be restored");
        }
        showGame(fresh(floors.get(STARTING_FLOOR)), true);
    }

    private void startNew() {
        if (saves != null) {
            saves.delete();
        }
        pendingSave = null;
        showGame(fresh(floors.get(STARTING_FLOOR)), true);
    }

    private GameState fresh(FloorDefinition floor) {
        var state = GameState.start(floor);
        for (String spellId : floor.startingSpells()) {
            state.player().learnSpell(spellId);
        }
        for (String markId : floor.grantedAtStart()) {
            state.floorState().addMark(markId);
        }
        return state;
    }

    private void showGame(GameState state, boolean persist) {
        this.state = state;
        this.persistProgress = persist;
        this.trackedFloorId = state.currentFloorId();
        this.trackedRoomId = state.currentRoomId();
        replaceScreen(new GameScreen(state, floors, roomsByFloor, spells, spirits, artifacts, creatures));
    }

    private void replaceScreen(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null) {
            previous.dispose();
        }
    }

    private void trackAndSave() {
        if (!persistProgress || state == null) {
            return;
        }
        String floorId = state.currentFloorId();
        String roomId = state.currentRoomId();
        if (floorId.equals(trackedFloorId) && roomId.equals(trackedRoomId)) {
            return;
        }
        trackedFloorId = floorId;
        trackedRoomId = roomId;
        persist();
    }

    private void persist() {
        if (!persistProgress || state == null || saves == null) {
            return;
        }
        try {
            saves.save(state.toSaveData());
        } catch (RuntimeException ex) {
            Gdx.app.log("TowerGame", "WARNING: save failed: " + ex.getMessage());
        }
    }

    private boolean debugRoomRequested() {
        return debugRoomId != null && !debugRoomId.isBlank();
    }

    private void applyDebugStartRoom(
            GameState state,
            Map<String, FloorDefinition> floors,
            Map<String, List<RoomDefinition>> roomsByFloor) {
        String floorId = findFloorId(roomsByFloor, debugRoomId);
        if (floorId == null) {
            return;
        }
        if (!floorId.equals(state.currentFloorId())) {
            FloorDefinition targetFloor = floors.get(floorId);
            if (targetFloor == null) {
                return;
            }
            state.enterFloor(targetFloor);
        }
        state.enterRoom(debugRoomId);
        Gdx.app.log("TowerGame", "Debug start room: " + debugRoomId);
    }

    private static String findFloorId(Map<String, List<RoomDefinition>> roomsByFloor, String roomId) {
        for (var entry : roomsByFloor.entrySet()) {
            List<RoomDefinition> rooms = entry.getValue();
            if (rooms == null) {
                continue;
            }
            for (RoomDefinition room : rooms) {
                if (room != null && room.sameId(roomId)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private static void loadFloors(
            JsonDataLoader loader,
            String floorId,
            Map<String, FloorDefinition> floors,
            Map<String, List<RoomDefinition>> roomsByFloor) {
        if (floorId == null || floorId.isBlank() || floors.containsKey(floorId)) {
            return;
        }
        FloorDefinition floor = loader.loadFloor(floorId);
        List<RoomDefinition> rooms = loader.loadedRooms();
        floors.put(floor.id(), floor);
        roomsByFloor.put(floor.id(), rooms);
        for (RoomDefinition room : rooms) {
            for (RoomExit exit : room.getExits()) {
                if (exit.ascends()) {
                    loadFloors(loader, exit.targetFloorId(), floors, roomsByFloor);
                }
            }
        }
    }
}
