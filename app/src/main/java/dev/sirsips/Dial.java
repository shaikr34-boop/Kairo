package dev.sirsips;
import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.view.animation.LinearInterpolator;
final class Dial extends View {
    final Home home;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final boolean bar;
    float current=-1;
    ValueAnimator anim;
    Dial(Home h,boolean b){super(h);home=h;bar=b;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void progress(float target){
        target=Math.min(1,Math.max(0,target));
        if(target==current)return;
        if(anim!=null)anim.cancel();
        if(current<0||!home.motion()||!isAttachedToWindow()){current=target;invalidate();return;}
        anim=ValueAnimator.ofFloat(current,target);
        anim.setInterpolator(new LinearInterpolator());anim.setDuration(250);
        anim.addUpdateListener(v->{current=(float)v.getAnimatedValue();invalidate();});anim.start();
    }
    protected void onDetachedFromWindow(){if(anim!=null)anim.cancel();super.onDetachedFromWindow();}
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight(),r=Math.min(w,h)/2;
        p.setColor(home.dark?0xff333745:0xffdfe1f0);p.setStyle(Paint.Style.FILL);
        if(bar){c.drawRoundRect(0,0,w,h,h,h,p);p.setColor(home.mint);c.drawRoundRect(0,0,w*current,h,h,h,p);return;}
        c.translate(w/2,h/2);c.scale(r/50,r/50);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setStrokeCap(Paint.Cap.ROUND);
        c.drawCircle(0,0,45,p);p.setColor(home.mint);c.drawArc(-45,-45,45,45,-90,current*360,false,p);
        p.setStrokeWidth(.42f);p.setColor(home.muted);
        for(int i=0;i<60;i++){p.setAlpha(i%5==0?245:110);c.drawLine(0,-40,0,i%5==0?-37.7f:-39,p);c.rotate(6);}
        c.rotate(current*360);p.setStyle(Paint.Style.FILL);p.setColor(home.bg);c.drawCircle(0,-45,2.8f,p);
        p.setColor(home.mint);c.drawCircle(0,-45,2.2f,p);
    }
}
final class Horizon extends LinearLayout {
    final Home home;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path[] lines=new Path[100],faces=new Path[4];
    final Path star=new Path();
    Horizon(Home h){
        super(h);home=h;setOrientation(VERTICAL);setWillNotDraw(false);setClipToOutline(true);
        for(int n=0;n<4;n++)for(int k=0;k<25;k++){
            Path path=new Path();
            for(int x=0;x<=360;x+=3){
                double y=n==0?161-62*Math.sin((x-187)/90.)+8*Math.sin(x/23.)+6*Math.sin(x/11.):
                  n==1?181-70*Math.sin((x-117)/145.)+10*Math.sin(x/20.):
                  n==2?225-90*Math.sin((x-185)/93.)+6*Math.sin(x/15.):227-45*Math.cos((x-357)/78.)+7*Math.cos(x/16.);
                float a=(float)(y+k*(3.6+1.35*Math.cos(x/29.+n))+.015*k*k);
                if(x==0)path.moveTo(x,a);else path.lineTo(x,a);
            }
            lines[25*n+k]=path;
            if(k==0){Path face=new Path(path);face.lineTo(360,250);face.lineTo(0,250);face.close();faces[n]=face;}
        }
        star.moveTo(0,-7);star.lineTo(1.4f,-1.4f);star.lineTo(7,0);star.lineTo(1.4f,1.4f);
        star.lineTo(0,7);star.lineTo(-1.4f,1.4f);star.lineTo(-7,0);star.lineTo(-1.4f,-1.4f);star.close();
    }
    protected void onDraw(Canvas c){
        super.onDraw(c);
        float s=getWidth()/360f;c.save();c.translate(0,getHeight()-232*s);c.scale(s,s);
        pen.setColor(home.mint);pen.setStyle(Paint.Style.FILL);
        for(int i=0;i<39;i++){int x=145+(i*79)%212;if(x>=215)c.drawCircle(x,9+(i*i*37)%104,i%3==0?1.05f:.55f,pen);}
        c.drawCircle(281,89,32,pen);
        c.save();c.translate(229,50);c.drawPath(star,pen);c.translate(102,-15);c.scale(.6f,.6f);c.drawPath(star,pen);c.restore();
        for(int i=0;i<4;i++){
            pen.setColor(home.panel);pen.setStyle(Paint.Style.FILL);c.drawPath(faces[i],pen);
            pen.setColor(home.mint);pen.setStyle(Paint.Style.STROKE);
            for(int k=0;k<25;k++){pen.setStrokeWidth(k==0?1.12f:.8f);pen.setAlpha(k==0?229:133-3*k);c.drawPath(lines[i*25+k],pen);}
        }
        c.restore();
    }
}
