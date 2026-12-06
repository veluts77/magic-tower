package tower.domain.data;

import java.util.ArrayList;
import java.util.List;

public class SaveData {

    public static final int VERSION = 1;

    public int version = VERSION;
    public long savedAt;
    public String floorId = "";
    public String roomId = "";
    public List<String> visitedRoomIds = new ArrayList<>();
    public List<String> knownSpellIds = new ArrayList<>();
    public List<String> knownSpiritIds = new ArrayList<>();
    public List<EquippedArtifact> equippedArtifacts = new ArrayList<>();
    public List<String> masteryMarkIds = new ArrayList<>();
    public List<String> flags = new ArrayList<>();
    public List<RoomProgress> rooms = new ArrayList<>();

    public static class EquippedArtifact {
        public String id = "";
        public String effect = "";
    }

    public static class RoomProgress {
        public String roomId = "";
        public List<String> neutralizedCreatureIds = new ArrayList<>();
        public List<String> revealedObjectIds = new ArrayList<>();
        public List<String> openedContainerIds = new ArrayList<>();
        public List<String> takenObjectIds = new ArrayList<>();
        public List<String> summonedSpiritIds = new ArrayList<>();
        public List<ObjectCondition> objectConditions = new ArrayList<>();
    }

    public static class ObjectCondition {
        public String objectId = "";
        public String condition = "";
    }
}
