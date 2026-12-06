package tower.engine.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import tower.domain.data.SaveData;
import tower.domain.service.SaveService;

import java.util.ArrayList;
import java.util.List;

import static com.badlogic.gdx.utils.JsonValue.ValueType.array;
import static com.badlogic.gdx.utils.JsonValue.ValueType.object;
import static com.badlogic.gdx.utils.JsonWriter.OutputType.json;

public class GdxSaveService implements SaveService {

    static final String PATH = "tower-game/save.json";

    private static final String LOG = "Save";

    private boolean reported;

    @Override
    public void save(SaveData data) {
        if (data == null) {
            Gdx.app.log(LOG, "WARNING: nothing to save");
            return;
        }
        try {
            FileHandle file = file();
            file.parent().mkdirs();
            file.writeString(write(data), false);
            if (!reported) {
                reported = true;
                Gdx.app.log(LOG, "Save file: " + path());
            }
        } catch (RuntimeException ex) {
            Gdx.app.log(LOG, "WARNING: save file could not be written: " + path() + " (" + ex.getMessage() + ")");
        }
    }

    @Override
    public SaveData load() {
        try {
            FileHandle file = file();
            if (!file.exists()) {
                return null;
            }
            return read(new JsonReader().parse(file));
        } catch (RuntimeException ex) {
            Gdx.app.log(LOG, "WARNING: save file could not be read: " + path() + " (" + ex.getMessage() + ")");
            return null;
        }
    }

    @Override
    public boolean exists() {
        try {
            return file().exists();
        } catch (RuntimeException ex) {
            Gdx.app.log(LOG, "WARNING: save file could not be checked: " + path() + " (" + ex.getMessage() + ")");
            return false;
        }
    }

    @Override
    public void delete() {
        try {
            FileHandle file = file();
            if (file.exists() && !file.delete()) {
                Gdx.app.log(LOG, "WARNING: save file could not be deleted: " + path());
            }
        } catch (RuntimeException ex) {
            Gdx.app.log(LOG, "WARNING: save file could not be deleted: " + path() + " (" + ex.getMessage() + ")");
        }
    }

    private static FileHandle file() {
        return Gdx.files.external(PATH);
    }

    private static String path() {
        try {
            return file().file().getAbsolutePath();
        } catch (RuntimeException ex) {
            return PATH;
        }
    }

    private static String write(SaveData data) {
        var root = new JsonValue(object);
        root.addChild("version", new JsonValue((long) data.version));
        root.addChild("savedAt", new JsonValue(data.savedAt));
        root.addChild("floorId", new JsonValue(text(data.floorId)));
        root.addChild("roomId", new JsonValue(text(data.roomId)));
        root.addChild("visitedRoomIds", strings(data.visitedRoomIds));
        root.addChild("knownSpellIds", strings(data.knownSpellIds));
        root.addChild("knownSpiritIds", strings(data.knownSpiritIds));
        root.addChild("equippedArtifacts", artifacts(data.equippedArtifacts));
        root.addChild("masteryMarkIds", strings(data.masteryMarkIds));
        root.addChild("flags", strings(data.flags));
        root.addChild("rooms", rooms(data.rooms));
        return root.prettyPrint(json, 0);
    }

    private static JsonValue strings(List<String> values) {
        var items = new JsonValue(array);
        if (values == null) {
            return items;
        }
        for (String value : values) {
            items.addChild(new JsonValue(text(value)));
        }
        return items;
    }

    private static JsonValue artifacts(List<SaveData.EquippedArtifact> artifacts) {
        var items = new JsonValue(array);
        if (artifacts == null) {
            return items;
        }
        for (SaveData.EquippedArtifact artifact : artifacts) {
            var item = new JsonValue(object);
            item.addChild("id", new JsonValue(artifact == null ? "" : text(artifact.id)));
            item.addChild("effect", new JsonValue(artifact == null ? "" : text(artifact.effect)));
            items.addChild(item);
        }
        return items;
    }

    private static JsonValue rooms(List<SaveData.RoomProgress> rooms) {
        var items = new JsonValue(array);
        if (rooms == null) {
            return items;
        }
        for (SaveData.RoomProgress room : rooms) {
            var item = new JsonValue(object);
            item.addChild("roomId", new JsonValue(room == null ? "" : text(room.roomId)));
            item.addChild("neutralizedCreatureIds", strings(room == null ? List.of() : room.neutralizedCreatureIds));
            item.addChild("revealedObjectIds", strings(room == null ? List.of() : room.revealedObjectIds));
            item.addChild("openedContainerIds", strings(room == null ? List.of() : room.openedContainerIds));
            item.addChild("takenObjectIds", strings(room == null ? List.of() : room.takenObjectIds));
            item.addChild("summonedSpiritIds", strings(room == null ? List.of() : room.summonedSpiritIds));
            item.addChild("objectConditions", conditions(room == null ? List.of() : room.objectConditions));
            items.addChild(item);
        }
        return items;
    }

    private static JsonValue conditions(List<SaveData.ObjectCondition> conditions) {
        var items = new JsonValue(array);
        if (conditions == null) {
            return items;
        }
        for (SaveData.ObjectCondition condition : conditions) {
            var item = new JsonValue(object);
            item.addChild("objectId", new JsonValue(condition == null ? "" : text(condition.objectId)));
            item.addChild("condition", new JsonValue(condition == null ? "" : text(condition.condition)));
            items.addChild(item);
        }
        return items;
    }

    private static SaveData read(JsonValue root) {
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("Save file is not an object");
        }
        var data = new SaveData();
        data.version = number(root, "version").asInt();
        JsonValue savedAt = root.get("savedAt");
        if (savedAt != null && !savedAt.isNumber()) {
            throw new IllegalArgumentException("Save timestamp is invalid");
        }
        data.savedAt = savedAt == null ? 0L : savedAt.asLong();
        data.floorId = requiredText(root, "floorId");
        data.roomId = requiredText(root, "roomId");
        data.visitedRoomIds = texts(root.get("visitedRoomIds"), "visitedRoomIds");
        data.knownSpellIds = texts(root.get("knownSpellIds"), "knownSpellIds");
        data.knownSpiritIds = texts(root.get("knownSpiritIds"), "knownSpiritIds");
        data.equippedArtifacts = readArtifacts(root.get("equippedArtifacts"));
        data.masteryMarkIds = texts(root.get("masteryMarkIds"), "masteryMarkIds");
        data.flags = texts(root.get("flags"), "flags");
        data.rooms = readRooms(root.get("rooms"));
        return data;
    }

    private static List<SaveData.EquippedArtifact> readArtifacts(JsonValue values) {
        var artifacts = new ArrayList<SaveData.EquippedArtifact>();
        for (JsonValue value : items(values, "equippedArtifacts")) {
            if (!value.isObject()) {
                throw new IllegalArgumentException("Save field is not an object: equippedArtifacts");
            }
            var artifact = new SaveData.EquippedArtifact();
            artifact.id = requiredText(value, "id");
            artifact.effect = requiredText(value, "effect");
            artifacts.add(artifact);
        }
        return artifacts;
    }

    private static List<SaveData.RoomProgress> readRooms(JsonValue values) {
        var rooms = new ArrayList<SaveData.RoomProgress>();
        for (JsonValue value : items(values, "rooms")) {
            if (!value.isObject()) {
                throw new IllegalArgumentException("Save field is not an object: rooms");
            }
            var room = new SaveData.RoomProgress();
            room.roomId = requiredText(value, "roomId");
            room.neutralizedCreatureIds = texts(value.get("neutralizedCreatureIds"), "neutralizedCreatureIds");
            room.revealedObjectIds = texts(value.get("revealedObjectIds"), "revealedObjectIds");
            room.openedContainerIds = texts(value.get("openedContainerIds"), "openedContainerIds");
            room.takenObjectIds = texts(value.get("takenObjectIds"), "takenObjectIds");
            room.summonedSpiritIds = texts(value.get("summonedSpiritIds"), "summonedSpiritIds");
            room.objectConditions = readConditions(value.get("objectConditions"));
            rooms.add(room);
        }
        return rooms;
    }

    private static List<SaveData.ObjectCondition> readConditions(JsonValue values) {
        var conditions = new ArrayList<SaveData.ObjectCondition>();
        for (JsonValue value : items(values, "objectConditions")) {
            if (!value.isObject()) {
                throw new IllegalArgumentException("Save field is not an object: objectConditions");
            }
            var condition = new SaveData.ObjectCondition();
            condition.objectId = requiredText(value, "objectId");
            condition.condition = requiredText(value, "condition");
            conditions.add(condition);
        }
        return conditions;
    }

    private static List<JsonValue> items(JsonValue values, String field) {
        if (values == null) {
            return List.of();
        }
        if (!values.isArray()) {
            throw new IllegalArgumentException("Save field is not a list: " + field);
        }
        var items = new ArrayList<JsonValue>();
        for (JsonValue child = values.child; child != null; child = child.next) {
            items.add(child);
        }
        return items;
    }

    private static List<String> texts(JsonValue values, String field) {
        var texts = new ArrayList<String>();
        for (JsonValue value : items(values, field)) {
            if (!value.isString()) {
                throw new IllegalArgumentException("Save field is not text: " + field);
            }
            String text = value.asString();
            if (text != null && !text.isBlank()) {
                texts.add(text);
            }
        }
        return texts;
    }

    private static JsonValue number(JsonValue root, String field) {
        JsonValue value = root.get(field);
        if (value == null || !value.isNumber()) {
            throw new IllegalArgumentException("Save field is not a number: " + field);
        }
        return value;
    }

    private static String requiredText(JsonValue root, String field) {
        JsonValue value = root.get(field);
        if (value == null || !value.isString()) {
            throw new IllegalArgumentException("Save field is not text: " + field);
        }
        String text = value.asString();
        return text == null ? "" : text;
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
