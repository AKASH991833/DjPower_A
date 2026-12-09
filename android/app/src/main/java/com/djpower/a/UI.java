package com.djpower.a;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class UI {
    static final int WHITE=Color.WHITE, MUTED=0xFFBEBBD7, PURPLE=0xFFA78BFA;
    static int dp(Context c,float n){return (int)(c.getResources().getDisplayMetrics().density*n+.5f);}
    static GradientDrawable bg(int color,int stroke,float radius,Context c){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius));d.setStroke(dp(c,1),stroke);return d;}
    static LinearLayout column(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    static TextView text(Context c,String text,int size,int color,boolean bold){TextView v=new TextView(c);v.setText(text);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(null,Typeface.BOLD);return v;}
    static void pad(View v,Context c,int x,int y){v.setPadding(dp(c,x),dp(c,y),dp(c,x),dp(c,y));}
    static LinearLayout.LayoutParams margin(Context c,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(c,top);return p;}
    static TextView button(Context c,String label){TextView b=text(c,label,15,0xFF12132C,true);b.setGravity(Gravity.CENTER);pad(b,c,15,15);b.setBackground(bg(PURPLE,0x55FFFFFF,15,c));return b;}
}
