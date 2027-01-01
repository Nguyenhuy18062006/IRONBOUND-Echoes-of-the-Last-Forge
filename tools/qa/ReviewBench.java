import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import com.badlogic.gdx.utils.Array;
import gearsmith.game.GearsmithGame;
import gearsmith.game.combat.DungeonEncounter;
import gearsmith.game.platformer.PlatformMotion;
import gearsmith.game.platformer.PlatformCombat;
import gearsmith.game.presentation.SurfaceEffects;
import java.lang.management.*;
import java.lang.reflect.*;
import java.util.*;

public final class ReviewBench extends ApplicationAdapter {
    static final String[] names = {"camp_idle", "running", "dash", "combo", "skills", "multiple_enemies", "boss", "vfx", "room_changes"};
    final GearsmithGame game = GearsmithGame.platformerPreview();
    final String mode;
    final int switches;
    GLProfiler profiler;
    int frame, scene, press = -1, horizontal = -1, bossChanges, operations, roomChanges, fixtureRestores;
    long previous, setupLoad, transitions, gcStart, maxHeap, textureBytes;
    int maxTextures, maxParticles, maxEnemies, draws, binds;
    final ArrayList<Double> cadence = new ArrayList<>(), cpu = new ArrayList<>();

    ReviewBench(String m) { mode=m; switches=m.equals("LIT")?1:m.equals("OFF")?2:0; }
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        int width = args.length > 1 ? Integer.parseInt(args[1]) : 960;
        c.setInitialVisible(false); c.setWindowedMode(width, width * 9 / 16); c.setForegroundFPS(60); c.useVsync(false);
        c.setPreferencesConfig(System.getProperty("ironbound.qa.work", "build/handoff/r531-review-work") + "/prefs/bench-"+args[0]+"/", Files.FileType.Local);
        new Lwjgl3Application(new ReviewBench(args[0]),c);
    }
    @Override public void create() {
        game.create();
        Input in=Gdx.input;
        Gdx.input=(Input)Proxy.newProxyInstance(Input.class.getClassLoader(), new Class[]{Input.class},(p,m,a)-> {
            if(m.getName().equals("isKeyJustPressed")) return (int)a[0]==R531ReviewCapture.replayKey(press);
            if(m.getName().equals("isButtonJustPressed")) return (int)a[0]==Input.Buttons.LEFT&&press==Input.Keys.F;
            if(m.getName().equals("isKeyPressed")) return (int)a[0]==horizontal;
            return m.invoke(in,a);
        });
        Graphics g=Gdx.graphics;
        Gdx.graphics=(Graphics)Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class[]{Graphics.class},(p,m,a)->
            m.getName().equals("getDeltaTime") ? 1f/60f : m.invoke(g,a));
        System.out.printf("HW|%s|%s|%s|%s|%d|%d%n",System.getProperty("os.name"),System.getProperty("java.version"),
            Gdx.gl.glGetString(GL20.GL_VERSION),Gdx.gl.glGetString(GL20.GL_RENDERER),Runtime.getRuntime().availableProcessors(),
            ((com.sun.management.OperatingSystemMXBean)ManagementFactory.getOperatingSystemMXBean()).getTotalPhysicalMemorySize());
        System.out.printf("DISPLAY|%dx%d|cap=60|vsync=false%n", Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        profiler=new GLProfiler(Gdx.graphics); profiler.enable();
    }
    static Object get(Object o,String key){try {Field f=o.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(o);}catch(Exception e){throw new IllegalStateException(key,e);}}
    static void setFloat(Object o,String key,float v){try {Field f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.setFloat(o,v);}catch(Exception e){throw new IllegalStateException(key,e);}}
    Object view(){return get(game,"platformerRoom");}
    DungeonEncounter encounter(Object v){return (DungeonEncounter)get(v,"encounter");}
    @Override public void resize(int w,int h){game.resize(w,h);}
    @Override public void render() {
        boolean measured=frame>=120;
        int t=frame-120;
        press=horizontal=-1;
        Object beforeView=view();
        boolean camp=(boolean)get(beforeView,"camp");
        if(scene==0 && frame<switches) press=Input.Keys.F2;
        else if(frame==4 && (scene<3||scene==8)!=camp) press=Input.Keys.F3;
        else if(frame>=8 && frame<18 && scene>=3 && scene<=7){
            int target=scene==6?8:0;
            if((int)get(beforeView,"enemyType")!=target)press=Input.Keys.F10;
        } else if(frame==20) press=Input.Keys.F7;
        else if(frame==25 && scene==4) press=Input.Keys.L;
        else if(frame==26 && scene==7) press=Input.Keys.F6;
        if(frame==30 && scene>=3 && scene<=7) stageActors();
        if(measured){
            if(scene==1 || scene==2){horizontal=(t/45)%2==0?Input.Keys.D:Input.Keys.A; if(scene==2&&t%55==0)press=Input.Keys.SHIFT_LEFT;}
            if(scene==3||scene==6||scene==7){if(t%8==0)press=Input.Keys.F; if(scene==7&&t%120==96)press=Input.Keys.X;}
            if(scene==4){if(t%65==0)press=Input.Keys.NUM_1;}
            if(scene==8 && t%54==0)press=Input.Keys.F3;
            if(t==0){previous=0;gcStart=gc();}
            if(scene>=3 && scene<=7 && t%120==0){
                if(encounter(view()).health()<encounter(view()).maxHealth()/2){encounter(view()).restorePools(encounter(view()).maxHealth(),encounter(view()).ammunition());fixtureRestores++;}
                if(scene==3||scene==4||scene==7) stageActors();
            }
        }
        long start=System.nanoTime();
        if(measured && previous!=0)cadence.add((start-previous)/1e6);
        if(measured)previous=start;
        profiler.reset(); game.render();
        long ns=System.nanoTime()-start;
        if(press==Input.Keys.F3 && view()!=beforeView){if(measured){roomChanges++;transitions+=ns;}else setupLoad=ns;}
        if(measured){
            cpu.add(ns/1e6); draws+=profiler.getDrawCalls(); binds+=profiler.getTextureBindings();
            Object v=view(); DungeonEncounter e=encounter(v);
            if(e.attackCommitted()||e.projectileFired()||((PlatformCombat)get(v,"combatInputs")).skills().committed()!=null)operations++;
            int alive=0;for(DungeonEncounter.Rat rat:e.rats())if(rat.hp>0)alive++;
            maxEnemies=Math.max(maxEnemies,alive);
            maxParticles=Math.max(maxParticles,((SurfaceEffects)get(v,"surfaceEffects")).activeParticles());
            if(t%20==0)sampleResources();
        }
        frame++;
        if(t+1==(scene==0?1800:300)){
            report();
            if(++scene==names.length) Gdx.app.exit();
            frame=0;cadence.clear();cpu.clear();draws=binds=operations=roomChanges=fixtureRestores=maxTextures=maxParticles=maxEnemies=0;
            setupLoad=transitions=maxHeap=textureBytes=0;
        }
    }
    void stageActors(){
        Object v=view(); PlatformMotion m=(PlatformMotion)get(v,"motion");
        setFloat(m,"x",420);setFloat(m,"previousX",420);
        int i=0;
        for(DungeonEncounter.Rat r:encounter(v).rats()){
            if(r.hp<=0)r.reset();
            r.x=456+(i++*17);r.y=m.y();
        }
    }
    void sampleResources(){
        maxHeap=Math.max(maxHeap,Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory());
        try {
            Field f=Texture.class.getDeclaredField("managedTextures");f.setAccessible(true);
            Map<?,?> all=(Map<?,?>)f.get(null);Array<?> a=(Array<?>)all.get(Gdx.app);
            if(a==null)return;
            long bytes=0; for(Object o:a){Texture tex=(Texture)o;bytes+=(long)tex.getWidth()*tex.getHeight()*4;}
            maxTextures=Math.max(maxTextures,a.size);textureBytes=Math.max(textureBytes,bytes);
        }catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    static long gc(){long n=0;for(GarbageCollectorMXBean b:ManagementFactory.getGarbageCollectorMXBeans())n+=Math.max(0,b.getCollectionTime());return n;}
    static double quantile(List<Double>a,double p){return a.get((int)Math.ceil(a.size()*p)-1);}
    void report(){
        Collections.sort(cadence);Collections.sort(cpu);
        double total=0,low=0;int n=cadence.size(), k=(int)Math.ceil(n*.01);
        for(int i=0;i<n;i++){total+=cadence.get(i);if(i>=n-k)low+=cadence.get(i);}
        System.out.printf(Locale.ROOT,"BENCH|%s|%s|%d|%.3f|%.3f|%.3f|%.3f|%.3f|%.3f|%.3f|%.3f|%.3f|%.3f|%d|%d|%.3f|%d|%d|%d|%d|%.3f|%.3f%n",
            mode,names[scene],cpu.size(),total/1000,1000*n/total,1000*k/low,1000/cadence.get(n-1),quantile(cadence,.5),quantile(cadence,.95),quantile(cadence,.99),quantile(cpu,.95),
            draws/(double)cpu.size(),binds/(double)cpu.size(),maxHeap,maxTextures,textureBytes/1048576d,maxParticles,maxEnemies,operations,fixtureRestores,
            gc()-gcStart+0d,roomChanges==0?Double.NaN:transitions/1e6/roomChanges);
    }
    @Override public void dispose(){profiler.disable();game.dispose();}
}
