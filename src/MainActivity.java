package dk.qlerup.githubwidget;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

public final class MainActivity extends Activity {
    private LinearLayout body;
    private Vault vault;
    private final Runnable poll=()->load("read","");
    private boolean loading;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        vault=new Vault(this);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(0xff0d131d);
        root.setPadding(18,6,18,6);
        root.setGravity(Gravity.CENTER_VERTICAL);
        ScrollView scroll=new ScrollView(this);
        body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));
        root.addView(button("Close",v->finish()));
        setContentView(root);
        load("read","");
    }

    private Button button(String text,View.OnClickListener action){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextColor(0xff62e6ab);
        b.setOnClickListener(action);
        return b;
    }

    private void label(String text,int size){
        TextView t=new TextView(this);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setPadding(12,4,0,4);
        t.setTextIsSelectable(true);
        body.addView(t);
    }

    private LinearLayout row(){
        LinearLayout line=new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(line);
        return line;
    }

    @Override protected void onStop(){
        body.removeCallbacks(poll);
        super.onStop();
    }

    private void load(String action,String value){
        if(loading)return;
        loading=true;
        body.removeCallbacks(poll);
        body.removeAllViews();
        label("GitHub Repos   ·   Updating…",20);
        Session.queue.execute(()->{
            try {
                if("signout".equals(action))vault.write(new JSONObject().put("stopped","Signed out"));
                if("login".equals(action))vault.write(new JSONObject());
                if("manual".equals(action))vault.write(new JSONObject().put("manual",true).put("token",value));
                if("filter".equals(action))vault.write(vault.read().put("filter",value));
                if("choices".equals(action)){
                    JSONObject data=vault.read();
                    String current=data.optString("filter","");
                    JSONArray all=new Account(vault,new GitHub()).pages(System.currentTimeMillis()/1000,true);
                    if(!all.getJSONObject(0).optBoolean("ready"))throw new IllegalStateException();
                    List<String> names=Session.choices(all);
                    runOnUiThread(()->choices(names,current));
                }else{
                    JSONObject page=Session.read(this).getJSONObject(0);
                    runOnUiThread(()->show(page));
                }
            }catch(Exception e){runOnUiThread(()->show(new JSONObject()));}
        });
    }

    private void show(JSONObject page){
        loading=false;
        if(isDestroyed())return;
        body.removeAllViews();
        boolean pending="Sign in with GitHub".equals(page.optString("notice"));
        if(page.optBoolean("ready")){
            label("@"+page.optString("login")+"   ·   "+page.optInt("count")+" repos   ·   "+
                page.optInt("issues")+" issues   ·   "+page.optInt("prs")+" PRs",21);
        }else{
            label(page.optString("notice",page.optString("error","Check account")),20);
            if(page.has("detail"))label(page.optString("detail")+"     "+page.optString("code"),19);
        }
        LinearLayout actions=row();
        if(!pending&&!page.optBoolean("ready"))actions.addView(button("Sign in with GitHub",v->load("login","")));
        actions.addView(button("Refresh",v->load("read","")));
        if(page.optBoolean("ready") || "Repo not found".equals(page.optString("error")))
            actions.addView(button("Repositories",v->load("choices","")));
        if(!pending&&!page.optBoolean("ready"))actions.addView(button("Use token",v->manual()));
        actions.addView(button(pending?"Cancel":"Sign out",v->load("signout","")));
        if(pending&&!isFinishing())body.postDelayed(poll,7000);
    }

    private void choices(List<String> names,String current){
        loading=false;
        body.removeAllViews();
        Set<String> selected=new LinkedHashSet<>(Arrays.asList(current.split(",")));
        selected.retainAll(names);
        label("Repositories   ·   Leave all unchecked to include every accessible repo",17);
        LinearLayout actions=row();
        actions.addView(button("Save selection",v->load("filter",String.join(",",selected))));
        actions.addView(button("Use all",v->load("filter","")));
        actions.addView(button("Cancel",v->load("read","")));
        for(String name:names){
            CheckBox box=new CheckBox(this);
            box.setText(name);
            box.setChecked(selected.contains(name));
            box.setOnCheckedChangeListener((b,on)->{if(on)selected.add(name);else selected.remove(name);});
            body.addView(box);
        }
    }

    private void manual(){
        body.removeCallbacks(poll);
        body.removeAllViews();
        label("Optional read-only GitHub token   ·   Saved on Core",17);
        LinearLayout line=row();
        EditText token=new EditText(this);
        token.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setSingleLine(true);
        token.setSaveEnabled(false);
        line.addView(token,new LinearLayout.LayoutParams(0,-2,1));
        line.addView(button("Connect",v->{
            String value=token.getText().toString().trim();
            if(value.matches("[A-Za-z0-9_]{10,256}"))load("manual",value);
            else token.setError("Enter a GitHub access token");
        }));
        line.addView(button("Cancel",v->load("read","")));
    }
}
