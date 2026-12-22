package com.exhibit.cellplayer;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.WebView;

import org.json.JSONObject;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Runs against the actual bundled Android WebView. Separate import and verify
 * invocations deliberately kill the app process between them. */
public class SmokeRunner extends Instrumentation {
    private Bundle args;
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); args=arguments; start(); }
    @Override public void onStart() {
        Bundle report=new Bundle();
        try {
            if ("import".equals(args.getString("phase"))) importVideos();
            else verify();
            report.putString("stream","\nSMOKE_PASS "+args.getString("phase")+"\n");
            finish(Activity.RESULT_OK,report);
        } catch (Throwable ex) {
            report.putString("stream","\nSMOKE_FAIL "+android.util.Log.getStackTraceString(ex)+"\n");
            finish(Activity.RESULT_CANCELED,report);
        }
    }
    private void require(boolean ok,String error) { if(!ok) throw new AssertionError(error); }
    private void importVideos() throws Exception {
        Context context=getTargetContext();
        ByteArrayOutputStream fixture=new ByteArrayOutputStream();
        try(InputStream in=getContext().getAssets().open("video.b64")){
            byte[] buffer=new byte[8192]; int n; while((n=in.read(buffer))!=-1)fixture.write(buffer,0,n);
        }
        byte[] bytes=Base64.decode(fixture.toByteArray(),Base64.DEFAULT);
        ContentValues values=new ContentValues();
        values.put(MediaStore.Video.Media.DISPLAY_NAME,"exhibit-smoke.mp4");
        values.put(MediaStore.Video.Media.MIME_TYPE,"video/mp4");
        values.put(MediaStore.Video.Media.RELATIVE_PATH,"Movies/ExhibitSmoke");
        Uri source=context.getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,values);
        require(source!=null,"could not create user-media fixture");
        try(OutputStream out=context.getContentResolver().openOutputStream(source)){out.write(bytes);}
        VideoStore store=new VideoStore(context);
        for(String scope:VideoStore.SCOPES) store.importVideo(scope,source);
        require(context.getContentResolver().delete(source,null,null)==1,"source deletion failed");
        JSONObject persisted=new JSONObject(store.snapshot());
        for(String scope:VideoStore.SCOPES) require(persisted.getJSONArray(scope).length()==1,"missing "+scope);
    }
    private String js(WebView web,String expression) throws Exception {
        CountDownLatch latch=new CountDownLatch(1);
        AtomicReference<String> result=new AtomicReference<>();
        runOnMainSync(()->web.evaluateJavascript(expression,value->{result.set(value);latch.countDown();}));
        require(latch.await(10,TimeUnit.SECONDS),"JS callback timed out");
        return result.get();
    }
    private void waitFor(WebView web,String condition,String label) throws Exception {
        long end=System.currentTimeMillis()+25000;
        while(System.currentTimeMillis()<end) {
            if("true".equals(js(web,"Boolean("+condition+")")))return;
            Thread.sleep(250);
        }
        throw new AssertionError("Timed out: "+label+" / "+js(web,"(()=>{var v=document.querySelector('video');return v?{src:v.src,ready:v.readyState,error:v.error&&v.error.code,width:innerWidth,height:innerHeight}:{} })()"));
    }
    private void viewport(WebView web) throws Exception {
        waitFor(web,"document.querySelector('body > .is-fullscreen')","fullscreen overlay");
        String result=js(web,"(()=>{var f=document.querySelector('body > .is-fullscreen');var r=f.getBoundingClientRect();var b=Array.from(f.querySelectorAll('.screen-exit,.screen-seek,.screen-bottom,.screen-prev,.screen-next')).every(function(e){var q=e.getBoundingClientRect();return q.left>=-1&&q.top>=-1&&q.right<=innerWidth+1&&q.bottom<=innerHeight+1});return Math.abs(r.left)<1&&Math.abs(r.top)<1&&Math.abs(r.width-innerWidth)<1&&Math.abs(r.height-innerHeight)<1&&b&&document.querySelectorAll('video').length===1})()");
        require("true".equals(result),"fullscreen viewport or controls clipped");
        require("true".equals(js(web,"window.ExhibitPlayer.exitFullscreen()")),"could not exit fullscreen");
        waitFor(web,"document.querySelectorAll('body > .is-fullscreen').length===0 && document.querySelectorAll('#app video').length===1","stage restoration");
    }
    private void verify() throws Exception {
        Context context=getTargetContext();
        JSONObject persisted=new JSONObject(new VideoStore(context).snapshot());
        for(String scope:VideoStore.SCOPES) require(persisted.getJSONArray(scope).length()==1,"failed restore after force-stop: "+scope);
        Intent intent=new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity=startActivitySync(intent);
        Field field=MainActivity.class.getDeclaredField("webView");field.setAccessible(true);WebView web=(WebView)field.get(activity);
        waitFor(web,"window.ExhibitPlayer && document.querySelector('#featured-video') && document.querySelector('#featured-video').readyState>=2","home stored video loads");
        waitFor(web,"document.querySelector('#featured-video').currentTime>0.1","home actual playback");
        js(web,"document.querySelector('[data-action=home-full]').click()");viewport(web);
        for(String scope:VideoStore.SCOPES) {
            if("home".equals(scope))continue;
            js(web,"location.hash='#/group/"+scope+"'");
            waitFor(web,"document.querySelectorAll('.video-card').length===1","category restored "+scope);
            js(web,"document.querySelector('.video-card').click()");
            waitFor(web,"document.querySelector('#main-video') && document.querySelector('#main-video').readyState>=2","stored video playback "+scope);
            js(web,"document.querySelector('[data-action=group-full]').click()");viewport(web);
        }
        runOnMainSync(activity::finish);
    }
}
