package dk.qlerup.githubwidget;

import java.io.*;
import java.net.*;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

class GitHub {
    static final String APP = "ultrabar-github-repos";
    static final String OWNER = "qlerup";
    static final String DEVICE = "github.com/login/device";
    static final String INSTALL = "github.com/apps/"+APP+"/installations/new";
    static final String FIELDS = "name stargazerCount forkCount issues(states:OPEN){totalCount} pullRequests(states:OPEN){totalCount}";

    static class Problem extends IOException {
        final int status;
        Problem(int status, String message) { super(message); this.status=status; }
    }

    JSONObject request(String path, String token, JSONObject body) throws IOException, JSONException {
        boolean auth = path.startsWith("/login/");
        String host = auth ? "github.com" : "api.github.com";
        HttpsURLConnection c=(HttpsURLConnection)new URL("https://"+host+path).openConnection();
        try {
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(5000);
            c.setReadTimeout(8000);
            c.setRequestProperty("Accept","application/json");
            c.setRequestProperty("User-Agent","UltraBar-GitHub-Repos");
            if (token!=null && !auth) c.setRequestProperty("Authorization","Bearer "+token);
            if (body!=null) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type",auth?"application/x-www-form-urlencoded":"application/json");
                String payload=body.toString();
                if (auth) {
                    StringJoiner params=new StringJoiner("&");
                    for (Iterator<String> it=body.keys();it.hasNext();) {
                        String key=it.next();
                        params.add(key+"="+URLEncoder.encode(body.getString(key),"UTF-8"));
                    }
                    payload=params.toString();
                }
                try(OutputStream out=c.getOutputStream()) { out.write(payload.getBytes("UTF-8")); }
            }
            int status=c.getResponseCode();
            if (status!=200) throw new Problem(status,status==401?"Sign in again":
                status==404 && path.startsWith("/apps/")?"App registration pending":"GitHub "+status);
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            try(InputStream in=c.getInputStream()) {
                byte[] bytes=new byte[4096];
                int n;
                while((n=in.read(bytes))!=-1) {
                    if(data.size()+n>3000000) throw new Problem(0,"Response too large");
                    data.write(bytes,0,n);
                }
            }
            return new JSONObject(data.toString("UTF-8"));
        } finally { c.disconnect(); }
    }

    String client() throws Exception {
        JSONObject app=request("/apps/"+APP,null,null);
        if (!OWNER.equalsIgnoreCase(app.getJSONObject("owner").getString("login")) ||
                !APP.equals(app.getString("slug"))) throw new Problem(0,"Check app owner");
        JSONObject permissions=app.getJSONObject("permissions");
        for(Iterator<String> it=permissions.keys();it.hasNext();) {
            String name=it.next();
            if(!Arrays.asList("metadata","issues","pull_requests").contains(name)
                    || !"read".equals(permissions.getString(name))) throw new Problem(0,"Check app permissions");
        }
        if(!permissions.has("issues") || !permissions.has("pull_requests")) throw new Problem(0,"Check app permissions");
        return app.getString("client_id");
    }

    long installation(String token,long user) throws Exception {
        for(int p=1;p<=10;p++){
            JSONArray list=request("/user/installations?per_page=100&page="+p,token,null).getJSONArray("installations");
            for(int i=0;i<list.length();i++){
                JSONObject row=list.getJSONObject(i);
                if(row.getJSONObject("account").getLong("id")==user && APP.equals(row.getString("app_slug"))
                        && row.isNull("suspended_at")) return row.getLong("id");
            }
            if(list.length()<100)break;
        }
        return 0;
    }

    // Only query nodes granted to the personal installation, even for public repos.
    Map<String,JSONObject> installed(String token,long installation,long user) throws Exception {
        long start=System.nanoTime();
        Map<String,JSONObject> rows=new LinkedHashMap<>();
        for(int p=1;p<=20;p++){
            if(System.nanoTime()-start>30000000000L)throw new Problem(0,"Select fewer repos");
            JSONObject response=request("/user/installations/"+installation+"/repositories?per_page=50&page="+p,token,null);
            JSONArray repos=response.getJSONArray("repositories"), ids=new JSONArray();
            for(int i=0;i<repos.length();i++){
                JSONObject repo=repos.getJSONObject(i);
                if(!repo.getBoolean("archived") && repo.getJSONObject("owner").getLong("id")==user)
                    ids.put(repo.getString("node_id"));
            }
            if(ids.length()>0){
                String query="query($ids:[ID!]!){nodes(ids:$ids){... on Repository{"+FIELDS+"}}}";
                JSONObject result=request("/graphql",token,new JSONObject().put("query",query)
                    .put("variables",new JSONObject().put("ids",ids)));
                if(result.has("errors"))throw new Problem(0,"Check access");
                JSONArray nodes=result.getJSONObject("data").getJSONArray("nodes");
                if(nodes.length()!=ids.length())throw new Problem(0,"Check access");
                for(int i=0;i<nodes.length();i++){
                    JSONObject node=nodes.getJSONObject(i);
                    rows.put(node.getString("name").toLowerCase(Locale.ROOT),node);
                }
            }
            if(p*50>=response.getInt("total_count"))return rows;
        }
        throw new Problem(0,"Select fewer repos");
    }
}
