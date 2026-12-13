package dk.qlerup.githubwidget;

import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Repos {
    static final String QUERY = "query($after:String){viewer{login repositories(first:50,after:$after,"
        + "ownerAffiliations:[OWNER],isArchived:false){pageInfo{hasNextPage endCursor} nodes{"
        + "name stargazerCount forkCount issues(states:OPEN){totalCount} pullRequests(states:OPEN){totalCount}}}}}";

    static JSONArray error(String message) throws JSONException {
        return new JSONArray().put(new JSONObject().put("error",message));
    }

    static JSONArray pages(String token, String filter) throws JSONException {
        return pages(token,filter,"total",false);
    }

    static JSONArray pages(String token,String filter,String sort,boolean onlyOpen) throws JSONException {
        String cursor = null, login = "";
        Map<String,JSONObject> repos = new LinkedHashMap<>();
        long start = System.nanoTime();
        try {
            do {
                if (System.nanoTime()-start > 30000000000L || repos.size()>=1000)
                    return error("Too many repos");
                HttpsURLConnection c = (HttpsURLConnection)new URL("https://api.github.com/graphql").openConnection();
                try {
                    c.setInstanceFollowRedirects(false);
                    c.setReadTimeout(8000);
                    c.setConnectTimeout(5000);
                    c.setRequestMethod("POST");
                    c.setRequestProperty("Authorization","Bearer "+token);
                    c.setRequestProperty("Content-Type","application/json");
                    c.setRequestProperty("User-Agent","UltraBar-GitHub-Repos");
                    c.setDoOutput(true);
                    JSONObject body = new JSONObject().put("query",QUERY)
                        .put("variables",new JSONObject().put("after",cursor==null?JSONObject.NULL:cursor));
                    try (OutputStream out=c.getOutputStream()) { out.write(body.toString().getBytes("UTF-8")); }
                    int status = c.getResponseCode();
                    if (status==401) return error("Check token");
                    if (status!=200) return error("GitHub "+status);
                    ByteArrayOutputStream data = new ByteArrayOutputStream();
                    try (InputStream in=c.getInputStream()) {
                        byte[] bytes=new byte[4096];
                        int n;
                        while ((n=in.read(bytes))!=-1) {
                            if (data.size()+n>1000000) return error("Response too large");
                            data.write(bytes,0,n);
                        }
                    }
                    JSONObject result=new JSONObject(data.toString("UTF-8"));
                    if (result.has("errors")) return error("Check access");
                    JSONObject viewer=result.getJSONObject("data").getJSONObject("viewer");
                    login=viewer.getString("login");
                    JSONObject connection=viewer.getJSONObject("repositories");
                    JSONArray nodes=connection.getJSONArray("nodes");
                    for (int i=0;i<nodes.length();i++) {
                        JSONObject node=nodes.getJSONObject(i);
                        repos.put(node.getString("name").toLowerCase(Locale.ROOT),node);
                    }
                    JSONObject info=connection.getJSONObject("pageInfo");
                    cursor=info.getBoolean("hasNextPage")?info.getString("endCursor"):null;
                } finally { c.disconnect(); }
            } while (cursor!=null);
            return summarize(login,repos,filter,sort,onlyOpen);
        } catch (IOException e) { return error("Core offline"); }
        catch (JSONException | IllegalArgumentException e) { return error("Check access"); }
    }

    static JSONArray summarize(String login, Map<String,JSONObject> repos, String filter) throws JSONException {
        return summarize(login,repos,filter,"total",false);
    }

    static JSONArray summarize(String login, Map<String,JSONObject> repos, String filter,
                               String sort,boolean onlyOpen) throws JSONException {
        Set<String> selected=new LinkedHashSet<>();
        for (String part:filter.toLowerCase(Locale.ROOT).split(",")) if (!part.trim().isEmpty()) selected.add(part.trim());
        if (!repos.keySet().containsAll(selected)) return error("Repo not found");
        List<JSONObject> rows=new ArrayList<>();
        long issues=0, prs=0, stars=0, forks=0;
        for (String name:selected.isEmpty()?repos.keySet():selected) {
            JSONObject node=repos.get(name);
            int i=node.getJSONObject("issues").getInt("totalCount");
            int p=node.getJSONObject("pullRequests").getInt("totalCount");
            int s=node.getInt("stargazerCount"), f=node.getInt("forkCount");
            if(onlyOpen && i==0 && p==0)continue;
            issues+=i; prs+=p; stars+=s; forks+=f;
            rows.add(new JSONObject().put("name",node.getString("name")).put("issues",i)
                .put("prs",p).put("stars",s).put("forks",f).put("total",i+p));
        }
        rows.sort((a,b)->{
            int order="name".equals(sort)?0:Integer.compare(b.optInt(sort),a.optInt(sort));
            return order!=0?order:a.optString("name").compareToIgnoreCase(b.optString("name"));
        });
        int count=rows.size(), pages=Math.max(1,(count+4)/5);
        JSONArray result=new JSONArray();
        for (int n=0;n<pages;n++) {
            result.put(new JSONObject().put("ready",true).put("login",login).put("count",count)
                .put("issues",issues).put("prs",prs).put("stars",stars).put("forks",forks)
                .put("total",issues+prs).put("page",(n+1)+" / "+pages)
                .put("rows",new JSONArray(rows.subList(n*5,Math.min(count,n*5+5)))));
        }
        return result.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>130000
            ? error("Select fewer repos") : result;
    }
}
