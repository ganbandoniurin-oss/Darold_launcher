package com.darold.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.graphics.PorterDuff;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private LauncherView launcherView;
    private boolean screenWasTurnedOff = false;
    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                screenWasTurnedOff = true;
            } else if (Intent.ACTION_SCREEN_ON.equals(action) && screenWasTurnedOff) {
                screenWasTurnedOff = false;
                if (launcherView != null) {
                    launcherView.showLockScreen();
                }
            }
        }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(0);
        launcherView = new LauncherView();
        setContentView(launcherView);
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        registerReceiver(screenReceiver, filter);
    }
    @Override protected void onDestroy() {
        try { unregisterReceiver(screenReceiver); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        if (launcherView != null) launcherView.loadApps();
    }

    private class LauncherView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ArrayList<ResolveInfo> apps = new ArrayList<ResolveInfo>();
        private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());
        private float scale, downY;
        private int width, height;
        private boolean lockScreen = false;

        LauncherView() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); loadApps(); }

        void showLockScreen() {
            lockScreen = true;
            invalidate();
        }

        void loadApps() {
            apps.clear();
            Intent query = new Intent(Intent.ACTION_MAIN, null);
            query.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> found = getPackageManager().queryIntentActivities(query, 0);
            for (ResolveInfo info : found) {
                if (!info.activityInfo.packageName.equals(getPackageName())) apps.add(info);
            }
            invalidate();
        }

        private void fill(Canvas c, int color) { p.setStyle(Paint.Style.FILL); p.setColor(color); }
        private void round(Canvas c, float l, float t, float r, float b, float radius, int color) {
            fill(c, color); c.drawRoundRect(new RectF(l,t,r,b), radius, radius, p);
        }
        private void text(Canvas c, String s, float x, float y, float size, int color, Typeface face, Paint.Align align) {
            fill(c,color); p.setTextSize(size); p.setTypeface(face); p.setTextAlign(align); c.drawText(s,x,y,p);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            width=getWidth(); height=getHeight(); scale=width/360f;
            c.drawColor(0xff080808);
            if (lockScreen) drawLock(c); else drawHome(c);
        }

        private void drawLock(Canvas c) {
            // Quiet monochrome wallpaper with soft, oversized light shapes.
            fill(c,0xff111111);
            p.setAlpha(70); c.drawCircle(width*0.78f,height*0.68f,150*scale,p);
            p.setAlpha(35); c.drawCircle(width*0.12f,height*0.88f,125*scale,p); p.setAlpha(255);
            text(c,"DAROLD",width/2f,58*scale,11*scale,0xffaaaaaa,Typeface.create("sans-serif-medium",0),Paint.Align.CENTER);
            text(c,"●",width/2f,112*scale,8*scale,0xffdddddd,Typeface.DEFAULT,Paint.Align.CENTER);
            text(c,timeFormat.format(new Date()),width/2f,height*0.36f,82*scale,Color.WHITE,Typeface.create("sans-serif-thin",0),Paint.Align.CENTER);
            text(c,dateFormat.format(new Date()),width/2f,height*0.36f+34*scale,14*scale,0xffc7c7c7,Typeface.create("sans-serif",0),Paint.Align.CENTER);
            round(c,width*0.34f,height*0.57f,width*0.66f,height*0.575f,3*scale,0xff777777);
            text(c,"Проведите вверх, чтобы открыть",width/2f,height*0.86f,13*scale,0xffdddddd,Typeface.create("sans-serif",0),Paint.Align.CENTER);
            text(c,"◉",width/2f,height*0.94f,23*scale,0xffeeeeee,Typeface.DEFAULT,Paint.Align.CENTER);
        }

        private void drawAppIcon(Canvas c, ResolveInfo info, float left, float top, float size) {
            Drawable d=info.loadIcon(getPackageManager());
            if(d!=null) {
                int save=c.save();
                d = d.mutate();
                d.setColorFilter(0xff555555, PorterDuff.Mode.SRC_IN);
                d.setBounds((int)left,(int)top,(int)(left+size),(int)(top+size));
                d.draw(c); c.restoreToCount(save);
            }
        }

        private void drawHome(Canvas c) {
            text(c,timeFormat.format(new Date()),22*scale,62*scale,24*scale,0xffeeeeee,Typeface.create("sans-serif-light",0),Paint.Align.LEFT);
            text(c,dateFormat.format(new Date()).toUpperCase(Locale.getDefault()),22*scale,84*scale,9*scale,0xff888888,Typeface.create("sans-serif-medium",0),Paint.Align.LEFT);

            float left=20*scale, gap=12*scale, top=112*scale;
            float w=(width-2*left-gap)/2f, h=90*scale;
            String[] labels={"ТЕЛЕФОН","СООБЩЕНИЯ","КАМЕРА","НАСТРОЙКИ"};
            String[] symbols={"☎","▰","◉","⚙"};
            int[] colors={0xff242424,0xff202020,0xff242424,0xff202020};
            for(int i=0;i<4;i++){
                int col=i%2,row=i/2; float x=left+col*(w+gap), y=top+row*(h+gap);
                round(c,x,y,x+w,y+h,19*scale,colors[i]);
                text(c,symbols[i],x+w/2f,y+47*scale,27*scale,Color.WHITE,Typeface.create("sans-serif",0),Paint.Align.CENTER);
                text(c,labels[i],x+w/2f,y+70*scale,9*scale,0xffbbbbbb,Typeface.create("sans-serif-medium",0),Paint.Align.CENTER);
            }
            float sectionY=top+2*(h+gap)+25*scale;
            text(c,"ПРИЛОЖЕНИЯ",left,sectionY,10*scale,0xff888888,Typeface.create("sans-serif-medium",0),Paint.Align.LEFT);
            int cols=4; float cell=(width-2*left)/cols; float iconSize=39*scale;
            int count=Math.min(apps.size(),12);
            for(int i=0;i<count;i++){
                int row=i/cols,col=i%cols;
                float x=left+col*cell+(cell-iconSize)/2f;
                float y=sectionY+18*scale+row*75*scale;
                drawAppIcon(c,apps.get(i),x,y,iconSize);
                String label=apps.get(i).loadLabel(getPackageManager()).toString();
                if(label.length()>10) label=label.substring(0,9)+"…";
                text(c,label,x+iconSize/2f,y+iconSize+14*scale,9*scale,0xffdddddd,Typeface.create("sans-serif",0),Paint.Align.CENTER);
            }
            text(c,"DAROLD  •  MINIMAL",width/2f,height-18*scale,9*scale,0xff777777,Typeface.create("sans-serif-medium",0),Paint.Align.CENTER);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float x=e.getX(), y=e.getY();
            if(e.getAction()==MotionEvent.ACTION_DOWN){downY=y;return true;}
            if(e.getAction()!=MotionEvent.ACTION_UP)return true;
            if(lockScreen){
                if(downY-y>35*scale){lockScreen=false;invalidate();}
                return true;
            }
            float left=20*scale,gap=12*scale,w=(width-2*left-gap)/2f,h=90*scale,top=112*scale;
            if(y>=top && y<top+2*(h+gap)){
                int col=x<width/2f?0:1,row=y<top+h?0:1,index=row*2+col;
                try{
                    Intent launch;
                    if(index==0) launch=new Intent(Intent.ACTION_DIAL);
                    else if(index==1){launch=new Intent(Intent.ACTION_MAIN);launch.addCategory("android.intent.category.APP_MESSAGING");}
                    else if(index==2) launch=new Intent("android.media.action.IMAGE_CAPTURE");
                    else launch=new Intent(android.provider.Settings.ACTION_SETTINGS);
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(launch);
                }catch(Exception ignored){}
                return true;
            }
            float sectionY=top+2*(h+gap)+25*scale+18*scale;
            if(y>=sectionY){
                int row=(int)((y-sectionY)/(75*scale)),col=(int)((x-left)/((width-2*left)/4f)),index=row*4+col;
                if(index>=0&&index<apps.size()&&index<12){
                    ResolveInfo info=apps.get(index);Intent launch=new Intent(Intent.ACTION_MAIN);
                    launch.addCategory(Intent.CATEGORY_LAUNCHER);
                    launch.setClassName(info.activityInfo.packageName,info.activityInfo.name);
                    try{startActivity(launch);}catch(Exception ignored){}
                }
            }
            return true;
        }
    }
}