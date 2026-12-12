package dk.qlerup.githubwidget;

import android.content.Context;
import org.json.*;
import java.util.*;

final class Session {
    // All reads, token rotation and changes use one queue in the app process.
    static final java.util.concurrent.ExecutorService queue=java.util.concurrent.Executors.newSingleThreadExecutor();
    static JSONArray read(Context context) throws JSONException {
        try {
            return new Account(new Vault(context),new GitHub()).pages(System.currentTimeMillis()/1000);
        } catch(GitHub.Problem e) {
            if(e.status==404)return new JSONArray().put(new JSONObject()
                .put("notice",e.getMessage()).put("detail","Open GitHub Repos on Core").put("code","Setup"));
            return Repos.error(e.getMessage());
        } catch(java.io.IOException e){return Repos.error("Core offline");}
        catch(Exception e){return Repos.error("Check account");}
    }

    static List<String> choices(JSONArray pages) throws Exception {
        List<String> result=new ArrayList<>();
        for(int p=0;p<pages.length();p++){
            JSONArray rows=pages.getJSONObject(p).optJSONArray("rows");
            if(rows!=null)for(int r=0;r<rows.length();r++)result.add(rows.getJSONObject(r).getString("name"));
        }
        Collections.sort(result,String.CASE_INSENSITIVE_ORDER);
        return result;
    }
}
