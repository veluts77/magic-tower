package tower.engine.input;

import tower.domain.data.ObjectDefinition;
import tower.engine.render.RoomLayout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ObjectPicker {

    private ObjectPicker() {
    }

    public static Pick pick(
            List<ObjectDefinition> visible, float x, float y, float screenWidth, float screenHeight) {
        if (visible == null || visible.isEmpty()) {
            return Pick.miss();
        }
        var ordered = new ArrayList<>(visible);
        ordered.sort(Comparator.comparingInt(ObjectDefinition::z));
        for (int index = ordered.size() - 1; index >= 0; index--) {
            ObjectDefinition object = ordered.get(index);
            if (object == null) {
                continue;
            }
            float[] box = RoomLayout.objectBox(object, screenWidth, screenHeight);
            if (RoomLayout.contains(box, x, y)) {
                return Pick.hit(object, box);
            }
        }
        return Pick.miss();
    }

    public static final class Pick {

        private final ObjectDefinition object;
        private final float[] box;

        private Pick(ObjectDefinition object, float[] box) {
            this.object = object;
            this.box = box;
        }

        public static Pick miss() {
            return new Pick(null, null);
        }

        public static Pick hit(ObjectDefinition object, float[] box) {
            return new Pick(object, box);
        }

        public boolean missed() {
            return object == null;
        }

        public ObjectDefinition object() {
            return object;
        }

        public float[] box() {
            return box;
        }
    }
}
