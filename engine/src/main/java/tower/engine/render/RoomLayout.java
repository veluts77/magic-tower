package tower.engine.render;

import tower.domain.data.ObjectDefinition;

import static tower.engine.render.ActionPanel.HEIGHT;

public final class RoomLayout {

    private RoomLayout() {
    }

    public static float[] objectBox(ObjectDefinition object, float screenWidth, float screenHeight) {
        float roomHeight = screenHeight - HEIGHT;
        float width = object.width() * screenWidth;
        float height = object.height() * roomHeight;
        float centerX = object.posX() * screenWidth;
        float centerY = HEIGHT + roomHeight - object.posY() * roomHeight;
        return new float[] {centerX - width / 2f, centerY - height / 2f, width, height};
    }

    public static boolean contains(float[] box, float x, float y) {
        return box != null
                && box.length >= 4
                && x >= box[0]
                && y >= box[1]
                && x < box[0] + box[2]
                && y < box[1] + box[3];
    }
}
