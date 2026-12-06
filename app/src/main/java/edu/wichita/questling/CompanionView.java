package edu.wichita.questling;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Original vector-drawn companion. No downloaded art or network access. */
public class CompanionView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ears=new Path(),star=new Path();
    public CompanionView(Context context) { super(context); setContentDescription("Pip, your smiling forest companion"); }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c); c.save();c.scale(getWidth()/120f,getHeight()/120f);
        p.setColor(Color.parseColor("#BBA1E4"));
        c.drawOval(24,30,98,105,p);
        ears.reset();ears.moveTo(27,52);ears.lineTo(24,15);ears.lineTo(50,35);
        ears.moveTo(74,35);ears.lineTo(101,15);ears.lineTo(95,55); c.drawPath(ears,p);
        p.setColor(Color.parseColor("#E8DAF7"));c.drawOval(38,65,84,99,p);
        p.setColor(Color.parseColor("#342749"));c.drawCircle(45,58,3,p);c.drawCircle(77,58,3,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f);c.drawArc(53,61,69,73,0,180,false,p);p.setStyle(Paint.Style.FILL);
        p.setColor(Color.parseColor("#EDACC6"));c.drawOval(30,63,43,69,p);c.drawOval(80,63,93,69,p);
        p.setColor(Color.parseColor("#F6D37B"));star.reset();
        for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float r=i%2==0?12:5;
            float x=60+(float)Math.cos(a)*r,y=27+(float)Math.sin(a)*r;if(i==0)star.moveTo(x,y);else star.lineTo(x,y);}
        star.close();c.drawPath(star,p);c.restore();
    }
}
