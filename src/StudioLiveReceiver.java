package dk.qlerup.githubwidget;

import android.content.*;
import org.json.*;
import java.io.*;
import java.nio.file.Files;

public final class StudioLiveReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!(context.getPackageName()+".STUDIO_LIVE").equals(intent.getAction())) return;
        PendingResult result=goAsync();
        Session.queue.execute(()->{
            try { handle(context); }
            catch(Exception ignored) { /* Do not log account data or service responses. */ }
            finally { result.finish(); }
        });
    }

    private static void handle(Context context) throws Exception {
        File dir=new File(context.getFilesDir(),"ultrabar-live");
        File input=new File(dir,"request.json");
        if(!input.isFile() || input.length()>32768)return;
        JSONObject req=new JSONObject(new String(Files.readAllBytes(input.toPath()),"UTF-8"));
        input.delete();
        if(req.getInt("api")!=1 || !"repos".equals(req.getString("widget"))
                || !"read".equals(req.getString("operation")))return;
        JSONObject reply=new JSONObject().put("api",1).put("revision",req.getString("revision"))
            .put("pages",Session.read(context,req.optJSONObject("settings")));
        File tmp=new File(dir,"response.tmp");
        Files.write(tmp.toPath(),reply.toString().getBytes("UTF-8"));
        if(!tmp.renameTo(new File(dir,"response.json")))tmp.delete();
    }
}
