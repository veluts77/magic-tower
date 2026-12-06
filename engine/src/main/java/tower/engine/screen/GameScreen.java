package tower.engine.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import tower.domain.action.ActionResult;
import tower.domain.action.GameAction;
import tower.domain.data.ArtifactDefinition;
import tower.domain.data.CreatureDefinition;
import tower.domain.data.FloorDefinition;
import tower.domain.data.ObjectDefinition;
import tower.domain.data.RoomDefinition;
import tower.domain.data.SpellDefinition;
import tower.domain.data.SpiritDefinition;
import tower.domain.logic.ActionExecutor;
import tower.domain.logic.ActionResolver;
import tower.domain.state.GameState;
import tower.engine.input.ObjectPicker;
import tower.engine.render.ActionPanel;
import tower.engine.render.GameFonts;
import tower.engine.render.RoomRenderer;
import tower.engine.ui.ContextMenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.badlogic.gdx.Input.Buttons.LEFT;
import static com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT;
import static tower.domain.action.ActionType.ASCEND;
import static tower.domain.action.ActionType.MOVE;
import static tower.engine.render.ActionPanel.HEIGHT;

public class GameScreen implements Screen {

    private final Map<String, FloorDefinition> floors;
    private final Map<String, List<RoomDefinition>> roomsByFloor;
    private final List<FloorDefinition> floorList;
    private final List<SpellDefinition> spells;
    private final List<SpiritDefinition> spirits;
    private final List<ArtifactDefinition> artifacts;
    private final List<CreatureDefinition> creatures;
    private final GameState state;
    private final ActionResolver resolver = new ActionResolver();
    private final ActionExecutor executor = new ActionExecutor();
    private final RoomRenderer roomRenderer = new RoomRenderer();
    private final ActionPanel actionPanel = new ActionPanel();
    private final ContextMenu menu = new ContextMenu();
    private final OrthographicCamera camera = new OrthographicCamera();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = GameFonts.create();
    private final Vector3 pointer = new Vector3();
    private String message = "";

    public GameScreen(
            GameState state,
            Map<String, FloorDefinition> floors,
            Map<String, List<RoomDefinition>> roomsByFloor,
            List<SpellDefinition> spells,
            List<SpiritDefinition> spirits,
            List<ArtifactDefinition> artifacts,
            List<CreatureDefinition> creatures) {
        if (state == null) {
            throw new IllegalArgumentException("Game state is missing");
        }
        this.state = state;
        this.floors = new LinkedHashMap<>();
        if (floors != null) {
            this.floors.putAll(floors);
        }
        this.roomsByFloor = new LinkedHashMap<>();
        if (roomsByFloor != null) {
            for (var entry : roomsByFloor.entrySet()) {
                List<RoomDefinition> roomList = entry.getValue();
                this.roomsByFloor.put(entry.getKey(), roomList == null ? List.of() : List.copyOf(roomList));
            }
        }
        this.floorList = List.copyOf(this.floors.values());
        this.spells = spells == null ? List.of() : List.copyOf(spells);
        this.spirits = spirits == null ? List.of() : List.copyOf(spirits);
        this.artifacts = artifacts == null ? List.of() : List.copyOf(artifacts);
        this.creatures = creatures == null ? List.of() : List.copyOf(creatures);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void show() {
    }

    @Override
    public void render(float delta) {
        camera.update();
        updatePointer();
        applyInput();
        if (menu.isOpen()) {
            menu.pointAt(pointer.x, pointer.y);
        }
        RoomDefinition room = currentRoom();
        float width = camera.viewportWidth;
        float height = camera.viewportHeight;

        Gdx.gl.glClearColor(0.08f, 0.08f, 0.10f, 1f);
        Gdx.gl.glClear(GL_COLOR_BUFFER_BIT);

        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        roomRenderer.draw(room, shapes, batch, font, width, height, state);
        actionPanel.drawChrome(shapes, width);
        actionPanel.draw(progress(), message, batch, font, width);
        menu.draw(shapes, batch, font);
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        camera.setToOrtho(false, width, height);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
    }

    @Override
    public void dispose() {
        roomRenderer.dispose();
        shapes.dispose();
        batch.dispose();
        font.dispose();
    }

    public boolean closeMenuIfOpen() {
        if (!menu.isOpen()) {
            return false;
        }
        closeMenu();
        return true;
    }

    private void updatePointer() {
        if (camera.viewportWidth <= 0f || camera.viewportHeight <= 0f) {
            return;
        }
        pointer.set(Gdx.input.getX(), Gdx.input.getY(), 0f);
        camera.unproject(pointer);
    }

    private void applyInput() {
        if (!Gdx.input.isButtonJustPressed(LEFT) || camera.viewportWidth <= 0f || camera.viewportHeight <= 0f) {
            return;
        }
        if (menu.isOpen()) {
            if (menu.contains(pointer.x, pointer.y)) {
                GameAction action = menu.actionAt(pointer.x, pointer.y);
                if (action != null) {
                    message = text(run(action));
                    closeMenu();
                }
                return;
            }
            closeMenu();
            return;
        }
        if (pointer.y < HEIGHT) {
            return;
        }
        ObjectPicker.Pick pick = ObjectPicker.pick(
                state.visibleObjects(currentRoom()),
                pointer.x,
                pointer.y,
                camera.viewportWidth,
                camera.viewportHeight);
        if (!pick.missed()) {
            if (pick.object().isDecorative()) {
                return;
            }
            openMenu(actionsFor(pick.object()), pick.object(), pick.box());
            return;
        }
        openMenu(roomActions(), null, null);
    }

    private void openMenu(List<GameAction> actions, ObjectDefinition object, float[] avoid) {
        if (actions == null || actions.isEmpty()) {
            closeMenu();
            return;
        }
        if (object == null) {
            state.clearSelection();
        } else {
            state.selectObject(object.id());
        }
        menu.open(actions, pointer.x, pointer.y, avoid, camera.viewportWidth, camera.viewportHeight, font);
        if (!menu.isOpen()) {
            state.clearSelection();
        }
    }

    private void closeMenu() {
        menu.close();
        state.clearSelection();
    }

    private ActionResult run(GameAction action) {
        return executor.execute(state, rooms(), action, spells, spirits, artifacts, creatures, floor(), floorList);
    }

    private static String text(ActionResult result) {
        return result.message == null ? "" : result.message;
    }

    private List<GameAction> actionsFor(ObjectDefinition object) {
        var actions = new ArrayList<>(resolver.availableActions(state, rooms(), object.id(), spells, creatures));
        String transition = object.transition();
        if (transition == null) {
            return actions;
        }
        for (GameAction action : roomActions()) {
            if (transition.equals(action.target) && (action.type == MOVE || action.type == ASCEND)) {
                actions.add(action);
            }
        }
        return actions;
    }

    private List<GameAction> roomActions() {
        return resolver.availableActions(state, rooms(), spirits, floor());
    }

    private String progress() {
        FloorDefinition current = floor();
        if (current == null) {
            return "";
        }
        int earned = state.floorState().earnedCount();
        String line = "Marks: " + earned + "/" + current.markCount() + ", need " + current.ascentThreshold();
        if (current.ascentUnlocked(earned)) {
            return line + ". The way up is open.";
        }
        return line;
    }

    private FloorDefinition floor() {
        return floors.get(state.currentFloorId());
    }

    private List<RoomDefinition> rooms() {
        List<RoomDefinition> found = roomsByFloor.get(state.currentFloorId());
        return found == null ? List.of() : found;
    }

    private RoomDefinition currentRoom() {
        for (RoomDefinition room : rooms()) {
            if (room.sameId(state.currentRoomId())) {
                return room;
            }
        }
        return RoomDefinition.createNonExistingRoom();
    }
}
