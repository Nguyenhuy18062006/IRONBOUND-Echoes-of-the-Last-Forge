package gearsmith.game.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;

/** Ánh sáng theo tọa độ thế giới cho nhân vật, sau đó khôi phục shader của batch. */
public final class ForgeLighting implements Disposable {
    public enum Mode { OFF, LITE, LIT }

    private final ShaderProgram lite, lit;
    private ShaderProgram previous;
    private boolean active;
    private Mode mode = Mode.LITE;

    public ForgeLighting() {
        lite = compile("lite.frag");
        lit = compile("lit.frag");
    }

    private static ShaderProgram compile(String fragment) {
        String folder = "lighting/shaders/";
        try {
            ShaderProgram shader = new ShaderProgram(Gdx.files.internal(folder + "sprite.vert"),
                Gdx.files.internal(folder + fragment));
            if (shader.isCompiled()) {
                Gdx.app.debug("IRONBOUND shader", fragment + " OK");
                return shader;
            }
            Gdx.app.error("IRONBOUND shader", fragment + ": " + shader.getLog());
            shader.dispose();
        } catch (RuntimeException error) {
            Gdx.app.error("IRONBOUND shader", fragment, error);
        }
        return null;
    }

    public Mode mode() { return mode; }
    public void setMode(Mode mode) { this.mode = mode; }
    public boolean enabled() { return mode != Mode.OFF && (lite != null || lit != null && mode == Mode.LIT); }
    public boolean usesMaterial() { return mode == Mode.LIT && lit != null; }

    public void begin(SpriteBatch batch, Texture material, boolean flipped, float x, float y, boolean reduced) {
        if (mode == Mode.OFF) return;
        boolean detailed = usesMaterial() && material != null;
        ShaderProgram shader = detailed ? lit : lite;
        if (shader == null) return;
        previous = batch.getShader();
        batch.setShader(shader);
        active = true;
        shader.setUniformf("u_lightXY", x, y);
        shader.setUniformf("u_invRadius", 1f / 250);
        shader.setUniformf("u_lightRGB", 0.68f, 0.29f, 0.11f);
        shader.setUniformf("u_ambient", 0.88f, 0.90f, 0.96f);
        if (detailed) {
            material.bind(1);
            Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
            shader.setUniformi("u_material", 1);
            shader.setUniformf("u_flipX", flipped ? -1f : 1f);
            shader.setUniformf("u_glow", reduced ? 0.08f : 0.24f);
        }
    }

    public void end(SpriteBatch batch) {
        if (!active) return;
        batch.setShader(previous);
        previous = null;
        active = false;
    }

    @Override public void dispose() {
        if (lite != null) lite.dispose();
        if (lit != null) lit.dispose();
    }
}
