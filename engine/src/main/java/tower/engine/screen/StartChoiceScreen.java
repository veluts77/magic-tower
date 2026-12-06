package tower.engine.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import tower.engine.render.GameFonts;

import static com.badlogic.gdx.Input.Keys.NUM_1;
import static com.badlogic.gdx.Input.Keys.NUM_2;
import static com.badlogic.gdx.Input.Keys.NUMPAD_1;
import static com.badlogic.gdx.Input.Keys.NUMPAD_2;
import static com.badlogic.gdx.graphics.Color.WHITE;
import static com.badlogic.gdx.graphics.GL20.GL_COLOR_BUFFER_BIT;

public class StartChoiceScreen implements Screen {

    private final Runnable continueGame;
    private final Runnable newGame;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font = GameFonts.create(32);
    private final GlyphLayout layout = new GlyphLayout();
    private boolean chosen;

    public StartChoiceScreen(Runnable continueGame, Runnable newGame) {
        if (continueGame == null || newGame == null) {
            throw new IllegalArgumentException("Choice action is missing");
        }
        this.continueGame = continueGame;
        this.newGame = newGame;
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void show() {
    }

    @Override
    public void render(float delta) {
        if (choose()) {
            return;
        }
        Gdx.gl.glClearColor(0.08f, 0.08f, 0.10f, 1f);
        Gdx.gl.glClear(GL_COLOR_BUFFER_BIT);
        camera.update();
        batch.setProjectionMatrix(camera.combined);
        font.setColor(WHITE);
        float line = font.getLineHeight();
        float top = (camera.viewportHeight + line * 4f) / 2f;
        batch.begin();
        drawCentered("Tower Game", top);
        drawCentered("Продолжить игру (клавиша 1)", top - line * 2f);
        drawCentered("Начать заново (клавиша 2)", top - line * 3f);
        batch.end();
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
        batch.dispose();
        font.dispose();
    }

    private boolean choose() {
        if (chosen) {
            return true;
        }
        if (pressed(NUM_1, NUMPAD_1)) {
            chosen = true;
            continueGame.run();
            return true;
        }
        if (pressed(NUM_2, NUMPAD_2)) {
            chosen = true;
            newGame.run();
            return true;
        }
        return false;
    }

    private static boolean pressed(int row, int pad) {
        return Gdx.input.isKeyJustPressed(row) || Gdx.input.isKeyJustPressed(pad);
    }

    private void drawCentered(String text, float baseline) {
        layout.setText(font, text);
        font.draw(batch, text, (camera.viewportWidth - layout.width) / 2f, baseline);
    }
}
