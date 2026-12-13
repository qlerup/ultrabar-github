package dk.qlerup.githubwidget;

import java.util.*;
import org.json.*;

public class AccountTest {
    static class Memory implements Account.Storage {
        String saved="{}";
        public JSONObject read() throws Exception { return new JSONObject(saved); }
        public void write(JSONObject data){saved=data.toString();}
    }

    static class Mock extends GitHub {
        String state="authorization_pending";
        int polls=0, refreshes=0;
        boolean installed=true, wrongOwner=false;
        @Override JSONObject request(String path,String token,JSONObject body) throws JSONException {
            if(path.equals("/apps/"+APP))return new JSONObject().put("client_id","public")
                .put("slug",APP).put("owner",new JSONObject().put("login",wrongOwner?"other":OWNER))
                .put("permissions",new JSONObject().put("issues","read").put("pull_requests","read"));
            if(path.equals("/login/device/code"))return new JSONObject().put("device_code","private-device")
                .put("user_code","CODE-1234").put("interval",5).put("expires_in",900);
            if(path.equals("/login/oauth/access_token")){
                assert !body.has("client_secret");
                if(body.getString("grant_type").equals("refresh_token")){
                    assert body.getString("refresh_token").equals("private-refresh");
                    refreshes++;
                }else{
                    assert body.getString("device_code").equals("private-device");
                    polls++;
                    if(!state.equals("ok"))return new JSONObject().put("error",state);
                }
                return new JSONObject().put("access_token","private-access").put("expires_in",3600)
                    .put("refresh_token",refreshes>0?"private-rotated":"private-refresh");
            }
            assert token.equals("private-access");
            JSONObject owner=new JSONObject().put("login","example").put("id",1);
            if(path.equals("/user"))return owner;
            if(path.startsWith("/user/installations?"))return new JSONObject().put("installations",installed?
                new JSONArray().put(new JSONObject().put("account",owner).put("app_slug",APP).put("id",7)):new JSONArray());
            if(path.startsWith("/user/installations/7/repositories?")){
                JSONArray rows=new JSONArray();
                for(int i=0;i<3;i++)rows.put(new JSONObject().put("owner",owner).put("archived",i==2).put("node_id","repo"+i));
                return new JSONObject().put("repositories",rows).put("total_count",3);
            }
            if(path.equals("/graphql")){
                JSONArray ids=body.getJSONObject("variables").getJSONArray("ids");
                assert ids.length()==2 && ids.getString(1).equals("repo1");
                JSONArray rows=new JSONArray();
                for(int i=0;i<2;i++)rows.put(new JSONObject().put("name","Test"+i).put("stargazerCount",1).put("forkCount",0)
                    .put("issues",new JSONObject().put("totalCount",2)).put("pullRequests",new JSONObject().put("totalCount",3)));
                return new JSONObject().put("data",new JSONObject().put("nodes",rows));
            }
            throw new AssertionError(path);
        }
    }

    public static void main(String[] args) throws Exception {
        Memory vault=new Memory();
        Mock api=new Mock();
        Account a=new Account(vault,api);
        JSONArray code=a.pages(0);
        assert code.getJSONObject(0).getString("code").equals("CODE-1234");
        assert !code.toString().contains("private");
        a.pages(3);
        assert api.polls==0;
        a.pages(5);
        api.state="slow_down";
        a.pages(10);
        a.pages(15);
        assert api.polls==2;
        api.state="ok";api.installed=false;
        assert a.pages(20).getJSONObject(0).getString("code").equals("Install app");
        api.installed=true;
        JSONArray result=a.pages(21);
        assert result.getJSONObject(0).getInt("total")==10 && !result.toString().contains("private");
        vault.write(vault.read().put("filter","Test0"));
        assert a.pages(22).getJSONObject(0).getInt("total")==5;
        assert a.pages(23,true).getJSONObject(0).getInt("total")==10;
        JSONObject card=new JSONObject().put("connection","connect").put("repositories","Test1");
        assert a.widget(30,card).getJSONObject(0).getJSONArray("rows").getJSONObject(0).getString("name").equals("Test1");
        assert a.widget(31,new JSONObject().put("repositories","")).getJSONObject(0).getInt("total")==10;
        assert a.widget(32,new JSONObject().put("repositories","missing")).getJSONObject(0).has("error");
        assert a.widget(33,new JSONObject().put("connection","saved")).getJSONObject(0).getInt("total")==10;
        assert vault.read().getString("filter").equals("Test0");
        a.pages(3500);
        assert api.refreshes==1 && vault.saved.contains("private-rotated");
        assert a.widget(3600,new JSONObject().put("connection","logout")).getJSONObject(0).getString("notice").equals("Signed out");
        assert !vault.saved.contains("private");
        assert a.widget(3601,new JSONObject().put("connection","saved")).getJSONObject(0).getString("notice").equals("No saved login");
        assert a.widget(3602,card).getJSONObject(0).getString("notice").equals("Signed out");
        assert a.widget(3646,card).getJSONObject(0).getString("code").equals("CODE-1234");
        vault.saved="{}";a.pages(0);
        assert a.pages(900).getJSONObject(0).getString("notice").equals("Code expired");
        vault.saved="{}";a.pages(0);api.state="access_denied";
        assert a.pages(6).getJSONObject(0).getString("notice").equals("Access denied");
        assert !vault.saved.contains("private");
        vault.saved="{}";api.wrongOwner=true;
        try {a.pages(0);throw new AssertionError();}catch(GitHub.Problem expected){}
        System.out.println("Device flow, rate limits, expiry, denial, owner identity, rotation, filtering and redaction passed");
    }
}
