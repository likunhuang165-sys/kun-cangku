package com.exhibit.cellplayer;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int PICK_VIDEO = 100;
    private static final int BG = 0xff071b21, PANEL = 0xff123b40, MINT = 0xffa8dcc3, WHITE = 0xffedf7f1, MUTED = 0xffa7bfb8;
    private final String[][] names = {{"干细胞基础", "间充质干细胞", "造血干细胞", "诱导多能干细胞"}, {"免疫系统", "NK 细胞", "T 细胞", "CIK 细胞", "CAR-T 细胞"}};
    private final String[][][] titles = {
        {{"什么是干细胞", "干细胞的种类"}, {"认识间充质干细胞", "间充质干细胞专题"}, {"认识造血干细胞"}, {"认识 iPS 细胞"}},
        {{"免疫系统入门"}, {"什么是 NK 细胞", "NK 细胞如何工作"}, {"认识 T 细胞"}, {"认识 CIK 细胞"}, {"认识 CAR-T 细胞"}}
    };
    private final String[] groups = {"干细胞", "免疫细胞"};
    private LinearLayout root, body;
    private VideoView videoView;
    private SharedPreferences prefs;
    private int screen = 0, group = -1, topic = -1, video = -1;
    private boolean picking = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("videos", MODE_PRIVATE);
        getWindow().getDecorView().setSystemUiVisibility(5894 | 1024 | 512);
        showHome();
    }
    private int d(float v) { return (int)(getResources().getDisplayMetrics().density * v + .5f); }
    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable bg = new GradientDrawable(); bg.setColor(color); bg.setCornerRadius(d(radius));
        if (stroke != 0) bg.setStroke(d(1), stroke); return bg;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD); t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private LinearLayout vertical() { LinearLayout l = new LinearLayout(this); l.setOrientation(1); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(0); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : d(w), h < 0 ? h : d(h)); }
    private void pad(View v, int a, int b, int c, int e) { v.setPadding(d(a),d(b),d(c),d(e)); }
    private void base(String section, String title, Runnable back) {
        if (videoView != null) { videoView.stopPlayback(); videoView = null; }
        root = vertical(); root.setBackgroundColor(BG); setContentView(root);
        LinearLayout bar = row(); pad(bar,36,18,36,18); root.addView(bar,lp(-1,76));
        TextView brand = text("✳  细胞探索   /   CELL EXPLORATION",18,WHITE,true); bar.addView(brand,new LinearLayout.LayoutParams(0,-1,1));
        if (back != null) { Button b = button("← 返回",false); bar.addView(b,lp(105,44)); b.setOnClickListener(v->back.run()); }
        View line=new View(this); line.setBackgroundColor(0xff365b59); root.addView(line,lp(-1,1));
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=vertical(); pad(body,48,28,48,34); scroll.addView(body);
        body.addView(text(section,12,MINT,true),lp(-1,34));
        body.addView(text(title,42,WHITE,true),lp(-1,76));
    }
    private Button button(String title, boolean bright) {
        Button b=new Button(this); b.setAllCaps(false); b.setText(title); b.setTextSize(16);
        b.setTextColor(bright?BG:WHITE); b.setBackground(shape(bright?MINT:PANEL,12,bright?0:0xff48726b)); return b;
    }
    private interface IndexClick { void onClick(int index); }
    private void cards(String[] labels, String[] captions, IndexClick click) {
        LinearLayout wrap=row(); wrap.setGravity(Gravity.TOP); body.addView(wrap,lp(-1,-2));
        for(int i=0;i<labels.length;i++) {
            if(i>0 && i%3==0){wrap=row(); wrap.setGravity(Gravity.TOP); body.addView(wrap,lp(-1,-2));}
            final int index=i;
            LinearLayout card=vertical(); pad(card,26,24,26,22); card.setBackground(shape(i%2==0?0xff164941:0xff173c4b,14,0xff4b7870));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,d(205),1); cp.setMargins(d(8),d(8),d(8),d(8)); wrap.addView(card,cp);
            card.addView(text(String.format("%02d  /  EXPLORE",i+1),12,MINT,true),lp(-1,30));
            card.addView(text(labels[i],27,WHITE,true),new LinearLayout.LayoutParams(-1,0,1));
            card.addView(text(captions[i],13,MUTED,false),lp(-1,30));
            card.setOnClickListener(v->click.onClick(index));
        }
    }
    private void showHome(){ screen=0; group=topic=video=-1; base("CELL SCIENCE EXHIBITION", "探索细胞的微观世界",null);
        body.addView(text("请选择探索方向，观看展厅讲解视频。",17,MUTED,false),lp(-1,60));
        cards(groups,new String[]{"4 个细分主题  ·  6 个视频位  →","5 个细分主题  ·  6 个视频位  →"},i->showGroup(i));
    }
    private void showGroup(int g){screen=1;group=g;topic=video=-1;base(groups[g]+"  /  主题目录",groups[g],this::showHome);
        String[] c=new String[names[g].length];for(int i=0;i<c.length;i++)c[i]=titles[g][i].length+" 个视频  →";
        cards(names[g],c,i->showTopic(g,i));
    }
    private String key(int g,int t,int v){return g+"_"+t+"_"+v;}
    private void showTopic(int g,int t){screen=2;group=g;topic=t;video=-1;base(groups[g]+"  /  "+names[g][t]+"  /  视频讲解",names[g][t],()->showGroup(g));
        String[] captions=new String[titles[g][t].length];
        for(int i=0;i<captions.length;i++)captions[i]=prefs.contains(key(g,t,i))?"点击播放  ▶":"待添加视频  ·  点击配置";
        cards(titles[g][t],captions,i->showPlayer(g,t,i));
    }
    private void showPlayer(int g,int t,int v){screen=3;group=g;topic=t;video=v;
        base(groups[g]+"  /  "+names[g][t],titles[g][t][v],()->showTopic(g,t));
        String saved=prefs.getString(key(g,t,v),null);
        if(saved==null){body.addView(text("此视频尚未绑定。请从安卓设备中选择视频文件。",18,MUTED,false),lp(-1,70));}
        else {
            FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);body.addView(frame,lp(-1,390));
            videoView=new VideoView(this);frame.addView(videoView,new FrameLayout.LayoutParams(-1,-1));
            try {videoView.setVideoURI(Uri.parse(saved));MediaController controls=new MediaController(this);controls.setAnchorView(videoView);videoView.setMediaController(controls);videoView.start();}
            catch(Exception e){Toast.makeText(this,"视频无法打开，请重新绑定文件",Toast.LENGTH_LONG).show();}
            videoView.setOnErrorListener((mp,what,extra)->{Toast.makeText(this,"视频播放失败，请检查文件格式或重新绑定",Toast.LENGTH_LONG).show();return true;});
        }
        Button pick=button(saved==null?"选择视频文件":"更换视频文件",true);LinearLayout.LayoutParams p=lp(220,56);p.topMargin=d(25);body.addView(pick,p);
        pick.setOnClickListener(view->chooseVideo());
        body.addView(text("推荐 MP4（H.264 视频 / AAC 音频）。选择一次后，重启设备仍可播放。",13,MUTED,false),lp(-1,50));
    }
    private void chooseVideo(){Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.setType("video/*");intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);picking=true;startActivityForResult(intent,PICK_VIDEO);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);picking=false;
        if(request==PICK_VIDEO&&result==RESULT_OK&&data!=null&&data.getData()!=null){Uri uri=data.getData();
            try {getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                prefs.edit().putString(key(group,topic,video),uri.toString()).apply();showPlayer(group,topic,video);
            }catch(Exception e){Toast.makeText(this,"无法保存视频访问权限，请换一个文件位置",Toast.LENGTH_LONG).show();}
        }
    }
    @Override public void onBackPressed(){if(videoView!=null)videoView.stopPlayback();if(screen==3)showTopic(group,topic);else if(screen==2)showGroup(group);else showHome();}
    @Override protected void onPause(){super.onPause();if(videoView!=null)videoView.pause();}
    @Override protected void onResume(){super.onResume();getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);}
}

