package dk.qlerup.githubwidget;

import java.util.*;
import org.json.*;
import java.io.*;

public class ReposTest {
    public static void main(String[] args) throws Exception {
        Map<String,JSONObject> repos = new LinkedHashMap<>();
        assert Repos.summarize("sample", repos, "").getJSONObject(0).getInt("total")==0;
        for(int i=1;i<=7;i++){
            repos.put("test"+i,new JSONObject().put("name","Test"+i)
                .put("stargazerCount",2).put("forkCount",3)
                .put("issues",new JSONObject().put("totalCount",i))
                .put("pullRequests",new JSONObject().put("totalCount",1)));
        }
        JSONArray pages=Repos.summarize("sample", repos, "");
        assert pages.length()==2;
        JSONObject a=pages.getJSONObject(0);
        assert a.getInt("total")==35 && a.getInt("issues")==28 && a.getInt("prs")==7;
        assert a.getInt("stars")==14 && a.getInt("forks")==21;
        assert a.getJSONArray("rows").getJSONObject(0).getString("name").equals("Test7");
        assert pages.getJSONObject(1).getJSONArray("rows").length()==2;
        assert Repos.summarize("sample",repos,"Test1, test1,TEST7").getJSONObject(0).getInt("total")==10;
        assert Repos.summarize("sample",repos,"gone").getJSONObject(0).has("error");
        repos.get("test7").put("stargazerCount",0);
        repos.get("test1").put("stargazerCount",900);
        repos.get("test2").put("issues",new JSONObject().put("totalCount",0)).put("pullRequests",new JSONObject().put("totalCount",0));
        JSONObject sorted=Repos.summarize("sample",repos,"","stars",true).getJSONObject(0);
        assert sorted.getInt("count")==6 && sorted.getJSONArray("rows").getJSONObject(0).getString("name").equals("Test1");
        assert Repos.summarize("sample",repos,"test2","name",true).getJSONObject(0).getInt("count")==0;
        if(args.length>0){
            String token=new BufferedReader(new InputStreamReader(System.in)).readLine();
            JSONArray live=Repos.pages(token,"");
            if(!live.getJSONObject(0).optBoolean("ready"))throw new AssertionError(live.getJSONObject(0).optString("error"));
            System.out.println("GitHub read passed, pages: "+live.length());
        }
        System.out.println("Counts, filters, empty state and paging passed");
    }
}
