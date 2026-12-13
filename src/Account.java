package dk.qlerup.githubwidget;

import java.util.*;
import org.json.*;

final class Account {
    interface Storage {
        JSONObject read() throws Exception;
        void write(JSONObject data) throws Exception;
    }
    private final Storage storage;
    private final GitHub api;

    Account(Storage storage, GitHub api) { this.storage=storage; this.api=api; }

    private static JSONArray notice(String title,String detail,String code) throws JSONException {
        return new JSONArray().put(new JSONObject().put("notice",title).put("detail",detail).put("code",code));
    }

    private static void accept(JSONObject data, JSONObject result,long now) throws Exception {
        String token=result.getString("access_token");
        if(token.isEmpty())throw new GitHub.Problem(0,"Sign in again");
        data.put("token",token).put("refresh",result.optString("refresh_token",""))
            .put("expires",result.has("expires_in")?now+result.getLong("expires_in"):0);
        for(String key:Arrays.asList("device","code","due","interval","deadline"))data.remove(key);
    }

    private JSONArray stop(String message) throws Exception {
        storage.write(new JSONObject().put("stopped",message));
        return notice(message,"Sign out, then sign in again","Deploy");
    }

    private JSONArray authorize(JSONObject data,long now) throws Exception {
        if(data.has("stopped"))return notice(data.getString("stopped"),"Sign out, then sign in again","Deploy");
        if(!data.has("device")){
            String client=api.client();
            JSONObject start=api.request("/login/device/code",null,new JSONObject().put("client_id",client));
            if(!start.has("device_code"))return stop("Enable device flow");
            long interval=Math.max(5,start.optLong("interval",5));
            data.put("client",client).put("device",start.getString("device_code"))
                .put("code",start.getString("user_code")).put("deadline",now+start.getLong("expires_in"))
                .put("interval",interval).put("due",now+interval);
            storage.write(data);
        } else if(now>=data.getLong("deadline")) {
            return stop("Code expired");
        } else if(now>=data.getLong("due")){
            data.put("due",now+data.getLong("interval"));
            storage.write(data);
            JSONObject result=api.request("/login/oauth/access_token",null,new JSONObject()
                .put("client_id",data.getString("client")).put("device_code",data.getString("device"))
                .put("grant_type","urn:ietf:params:oauth:grant-type:device_code"));
            String error=result.optString("error","");
            if(error.isEmpty()){
                accept(data,result,now);
                storage.write(data);
                return null;
            }
            if(error.equals("slow_down")){
                long wait=Math.max(data.getLong("interval")+5,result.optLong("interval",0));
                data.put("interval",wait).put("due",now+wait);
                storage.write(data);
            } else if(!error.equals("authorization_pending")){
                return stop(error.equals("access_denied")?"Access denied":"Code expired");
            }
        }
        return notice("Sign in with GitHub",GitHub.DEVICE,data.getString("code"));
    }

    JSONArray pages(long now) throws Exception { return pages(now,false); }

    JSONArray pages(long now, boolean all) throws Exception {
        return pages(now,all,null);
    }

    // Only the app interprets package settings. Session state never enters a draft.
    JSONArray widget(long now,JSONObject settings) throws Exception {
        JSONObject data=storage.read();
        String action=settings.optString("connection","connect");
        if("logout".equals(action)){
            // Another placement can still be polling with the previous settings.
            // Keep the shared account signed out while any card requests it.
            storage.write(new JSONObject().put("logoutAt",now).put("stopped","Signed out"));
            return notice("Signed out","Select Sign in with GitHub","Deploy");
        }
        if("saved".equals(action) && !data.has("token"))
            return notice("No saved login","Choose Sign in with GitHub","Deploy");
        if("connect".equals(action) && data.has("logoutAt")){
            if(now-data.getLong("logoutAt")<45)
                return notice("Signed out","Waiting for all cards","Please wait");
            storage.write(new JSONObject());
        }
        return pages(now,false,settings);
    }

    private JSONArray pages(long now,boolean all,JSONObject settings) throws Exception {
        JSONObject data=storage.read();
        String filter=settings==null?(all?"":data.optString("filter","")):settings.optString("repositories","");
        String sort=settings==null?"total":settings.optString("sort","total");
        boolean onlyOpen=settings!=null && settings.optBoolean("onlyOpen");
        if(!data.has("token")){
            JSONArray pending=authorize(data,now);
            if(pending!=null)return pending;
        }
        if(data.optBoolean("manual"))return Repos.pages(data.getString("token"),filter,sort,onlyOpen);
        if(data.optLong("expires",0)>0 && now+300>=data.getLong("expires")){
            if(data.optString("refresh","").isEmpty())return stop("Sign in again");
            JSONObject result=api.request("/login/oauth/access_token",null,new JSONObject()
                .put("client_id",data.getString("client")).put("grant_type","refresh_token")
                .put("refresh_token",data.getString("refresh")));
            if(result.has("error"))return stop("Sign in again");
            accept(data,result,now);
            storage.write(data);
        }
        String token=data.getString("token");
        JSONObject user=api.request("/user",token,null);
        long id=user.getLong("id");
        long installation=api.installation(token,id);
        if(installation==0)return notice("Choose repositories",GitHub.INSTALL,"Install app");
        Map<String,JSONObject> repos=api.installed(token,installation,id);
        return Repos.summarize(user.getString("login"),repos,filter,sort,onlyOpen);
    }
}
