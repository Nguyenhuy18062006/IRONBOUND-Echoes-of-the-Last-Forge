import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.Pixmap;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.combat.DodgeAction;
import gearsmith.game.platformer.PlatformMotion;
import java.io.*;
import java.lang.reflect.Proxy;

public final class ReviewScenes extends ApplicationAdapter {
    final GearsmithGame game = GearsmithGame.platformerPreview();
    final int hero;
    final boolean boss;
    final String output;
    int frame, press=-1, held=-1;
    boolean dead,dashing,attack,phase;
    byte[] pixels;
    Process encode;
    OutputStream video;
    ReviewScenes(int hero, String output, boolean boss){this.hero=hero;this.output=output;this.boss=boss;}
    public static void main(String[] a){
        Lwjgl3ApplicationConfiguration c=new Lwjgl3ApplicationConfiguration();
        c.setInitialVisible(false);c.setWindowedMode(960,540);c.setForegroundFPS(60);c.useVsync(false);
        c.setPreferencesConfig(System.getProperty("ironbound.qa.work", "build/handoff/r531-review-work") + "/prefs/scenes/",Files.FileType.Local);
        new Lwjgl3Application(new ReviewScenes(Integer.parseInt(a[0]),a[1],a.length>2),c);
    }
    @Override public void create(){
        game.create(); Input in=Gdx.input; Graphics gr=Gdx.graphics;
        Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(),new Class[]{Input.class},(p,m,a)->{
            if(m.getName().equals("isKeyPressed"))return (int)a[0]==held;
            if(m.getName().equals("isKeyJustPressed"))return (int)a[0]==R531ReviewCapture.replayKey(press);
            if(m.getName().equals("isButtonJustPressed"))return (int)a[0]==Input.Buttons.LEFT&&press==Input.Keys.F;
            return m.invoke(in,a);
        });
        Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(),new Class[]{Graphics.class},(p,m,a)->m.getName().equals("getDeltaTime")?1f/60:m.invoke(gr,a));
        try{
            encode=new ProcessBuilder(System.getProperty("ironbound.qa.python", "python"),"-X","utf8","tools/record_r521.py","960","540",output+"/playback.mp4").redirectError(ProcessBuilder.Redirect.INHERIT).start();
            video=new BufferedOutputStream(encode.getOutputStream()); pixels=new byte[960*540*4];
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    @Override public void resize(int w,int h){game.resize(w,h);}
    @Override public void render(){
        held=press=-1;
        if(frame<hero)press=Input.Keys.F5;
        if(frame==5)press=Input.Keys.F3;
        Object v=ReviewBench.get(game,"platformerRoom");
        PlatformMotion m=(PlatformMotion)ReviewBench.get(v,"motion");
        DungeonEncounter e=(DungeonEncounter)ReviewBench.get(v,"encounter");
        if(boss){
            if(frame>=7&&frame<15)press=Input.Keys.F10;
            if(frame==40) e.rats()[0].hp=Math.max(1,e.rats()[0].maxHealth/5);
            if(frame==65){ReviewBench.setFloat(m,"x",420);ReviewBench.setFloat(m,"previousX",420);e.rats()[0].x=475;e.rats()[0].y=m.y();e.restorePools(1,e.ammunition());}
            if(frame==275 && dead)press=Input.Keys.F7;
        }else{
            if(frame==24){
                ReviewBench.setFloat(m,"x",420);ReviewBench.setFloat(m,"previousX",420);
                e.rats()[0].x=695; e.rats()[0].y=m.y();
            }
            if(frame>=26&&frame<58)held=Input.Keys.D;
            if(frame==41)press=Input.Keys.SHIFT_LEFT;
            if(frame==55||frame==58||frame==61)press=Input.Keys.F;
        }
        game.render();
        v=ReviewBench.get(game,"platformerRoom");e=(DungeonEncounter)ReviewBench.get(v,"encounter");
        if(frame>=34){
            if(!dashing&&((DodgeAction)ReviewBench.get(v,"dodge")).active()){dashing=true;System.out.println("DASH "+frame);}
            if(!attack&&e.swinging()){attack=true;System.out.println("ATTACK "+frame);}
            if(!dead&&e.health()==0){dead=true;System.out.println("DEATH "+frame);}
            if(dead&&frame==275&&e.health()>0)System.out.println("F7_RESET "+frame);
            if(boss&&!phase&&e.rats()[0].phaseTransition>0){phase=true;System.out.println("BOSS_PHASE "+frame);}
            Pixmap p=Pixmap.createFromFrameBuffer(0,0,960,540);
            try{p.getPixels().get(pixels);video.write(pixels);}catch(IOException ex){throw new IllegalStateException(ex);}finally{p.dispose();}
        }
        if(++frame==(boss?313:145))Gdx.app.exit();
    }
    @Override public void dispose(){try{video.close();if(encode.waitFor()!=0)throw new IllegalStateException("encoder");}catch(Exception e){throw new IllegalStateException(e);}finally{game.dispose();}}
}
