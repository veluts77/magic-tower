package tower.engine.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.Glyph;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import tower.domain.action.GameAction;

import java.util.ArrayList;
import java.util.List;

import static com.badlogic.gdx.graphics.Color.WHITE;
import static com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled;
import static com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Line;

public class ContextMenu {

    private static final float PAD_X = 12f;
    private static final float INSET = 4f;
    private static final float ROW_GAP = 8f;
    private static final float GAP = 4f;
    private static final Color FILL = new Color(0.14f, 0.14f, 0.18f, 1f);
    private static final Color HOVER = new Color(0.26f, 0.26f, 0.32f, 1f);
    private static final Color BORDER = new Color(0.75f, 0.75f, 0.82f, 1f);

    private final List<GameAction> actions = new ArrayList<>();
    private final GlyphLayout layout = new GlyphLayout();
    private float x;
    private float y;
    private float width;
    private float height;
    private float rowHeight;
    private float inkBelow;
    private float inkAbove;
    private int hovered = -1;
    private boolean open;

    public void open(
            List<GameAction> next,
            float clickX,
            float clickY,
            float[] avoid,
            float screenWidth,
            float screenHeight,
            BitmapFont font) {
        actions.clear();
        if (next != null) {
            for (GameAction action : next) {
                if (action != null && action.label != null && !action.label.isBlank()) {
                    actions.add(action);
                }
            }
        }
        if (actions.isEmpty() || font == null || screenWidth <= 0f || screenHeight <= 0f) {
            open = false;
            return;
        }
        measureInk(font);
        rowHeight = (float) Math.ceil(inkAbove - inkBelow + ROW_GAP);
        width = PAD_X * 2f;
        for (GameAction action : actions) {
            layout.setText(font, action.label);
            width = Math.max(width, (float) Math.ceil(layout.width) + PAD_X * 2f);
        }
        height = INSET * 2f + rowHeight * actions.size();
        if (width > screenWidth) {
            width = screenWidth;
        }
        if (height > screenHeight) {
            height = screenHeight;
        }
        place(clickX, clickY, avoid, screenWidth, screenHeight);
        open = true;
    }

    public void close() {
        open = false;
        actions.clear();
        hovered = -1;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean contains(float px, float py) {
        return open && px >= x && py >= y && px < x + width && py < y + height;
    }

    public void pointAt(float px, float py) {
        hovered = rowAt(px, py);
    }

    public GameAction actionAt(float px, float py) {
        int row = rowAt(px, py);
        if (row < 0) {
            return null;
        }
        return actions.get(row);
    }

    public void draw(ShapeRenderer shapes, SpriteBatch batch, BitmapFont font) {
        if (!open || actions.isEmpty() || font == null) {
            return;
        }
        shapes.begin(Filled);
        shapes.setColor(FILL);
        shapes.rect(x, y, width, height);
        if (hovered >= 0) {
            shapes.setColor(HOVER);
            shapes.rect(x + 2f, rowBottom(hovered), Math.max(0f, width - 4f), rowHeight);
        }
        shapes.end();

        shapes.begin(Line);
        shapes.setColor(BORDER);
        shapes.rect(x + 0.5f, y + 0.5f, Math.max(0f, width - 1f), Math.max(0f, height - 1f));
        shapes.end();

        font.setColor(WHITE);
        batch.begin();
        for (int index = 0; index < actions.size(); index++) {
            float center = rowBottom(index) + rowHeight / 2f;
            float baseline = Math.round(center - (inkBelow + inkAbove) / 2f);
            font.draw(batch, actions.get(index).label, x + PAD_X, baseline);
        }
        batch.end();
    }

    private void measureInk(BitmapFont font) {
        float pen = font.getData().ascent;
        float scaleY = font.getData().scaleY;
        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;
        for (GameAction action : actions) {
            String label = action.label;
            for (int i = 0; i < label.length(); i++) {
                Glyph glyph = font.getData().getGlyph(label.charAt(i));
                if (glyph == null || glyph.height <= 0) {
                    continue;
                }
                float bottom = pen + glyph.yoffset * scaleY;
                float top = bottom + glyph.height * scaleY;
                min = Math.min(min, bottom);
                max = Math.max(max, top);
            }
        }
        if (min > max) {
            min = 0f;
            max = font.getCapHeight();
        }
        inkBelow = min;
        inkAbove = max;
    }

    private float rowBottom(int index) {
        return y + INSET + (actions.size() - 1 - index) * rowHeight;
    }

    private int rowAt(float px, float py) {
        if (!contains(px, py) || rowHeight <= 0f) {
            return -1;
        }
        int fromEnd = (int) Math.floor((py - y - INSET) / rowHeight);
        int index = actions.size() - 1 - fromEnd;
        if (index < 0 || index >= actions.size()) {
            return -1;
        }
        return index;
    }

    private void place(float clickX, float clickY, float[] avoid, float screenWidth, float screenHeight) {
        float maxX = Math.max(0f, screenWidth - width);
        float maxY = Math.max(0f, screenHeight - height);
        float placedX = clamp(clickX, 0f, maxX);
        float placedY = clamp(clickY - height, 0f, maxY);
        if (avoid == null || !overlaps(placedX, placedY, avoid)) {
            setOrigin(placedX, placedY);
            return;
        }
        float[][] candidates = {
                {avoid[0] + avoid[2] + GAP, clickY - height},
                {avoid[0] - width - GAP, clickY - height},
                {clickX, avoid[1] + avoid[3] + GAP},
                {clickX, avoid[1] - height - GAP}
        };
        for (float[] candidate : candidates) {
            float candidateX = clamp(candidate[0], 0f, maxX);
            float candidateY = clamp(candidate[1], 0f, maxY);
            if (!overlaps(candidateX, candidateY, avoid)) {
                setOrigin(candidateX, candidateY);
                return;
            }
        }
        setOrigin(placedX, placedY);
    }

    private void setOrigin(float originX, float originY) {
        x = Math.round(originX);
        y = Math.round(originY);
    }

    private boolean overlaps(float left, float bottom, float[] box) {
        return left < box[0] + box[2]
                && left + width > box[0]
                && bottom < box[1] + box[3]
                && bottom + height > box[1];
    }

    private static float clamp(float value, float min, float max) {
        return Math.min(max, Math.max(min, value));
    }
}
