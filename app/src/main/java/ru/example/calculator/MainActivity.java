package ru.example.calculator;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class MainActivity extends Activity {
    private TextView display;
    private String current = "0", operator = "";
    private double stored = 0;
    private boolean fresh = true;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(18,18,24));
        getWindow().setNavigationBarColor(Color.rgb(18,18,24));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16,24,16,16);
        root.setBackgroundColor(Color.rgb(18,18,24));
        display = new TextView(this);
        display.setText("0"); display.setTextColor(Color.WHITE);
        display.setTextSize(48); display.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        display.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        display.setSingleLine(true); display.setPadding(8,24,8,24);
        root.addView(display,new LinearLayout.LayoutParams(-1,0,1));
        GridLayout grid = new GridLayout(this); grid.setColumnCount(4);
        String[][] keys={{"AC","⌫","±","÷"},{"7","8","9","×"},{"4","5","6","−"},{"1","2","3","+"},{"%","0",".","="}};
        for(String[] row:keys) for(String key:row){
            Button b=new Button(this); b.setText(key); b.setTextSize(23); b.setAllCaps(false); b.setTextColor(Color.WHITE);
            int color=key.matches("[÷×−+=]")?Color.rgb(255,149,0):key.matches("AC|⌫|±|%")?Color.rgb(75,78,91):Color.rgb(43,45,56);
            b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
            GridLayout.LayoutParams lp=new GridLayout.LayoutParams();
            lp.width=0; lp.height=(int)(getResources().getDisplayMetrics().density*72);
            lp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); lp.setMargins(5,5,5,5);
            grid.addView(b,lp); b.setOnClickListener(v->press(key));
        }
        root.addView(grid,new LinearLayout.LayoutParams(-1,-2)); setContentView(root);
    }
    private void show(){display.setText(current);}
    private String fmt(double v){
        if(Double.isNaN(v)||Double.isInfinite(v)) return "Ошибка";
        return BigDecimal.valueOf(v).setScale(8,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    private void press(String k){
        if(k.matches("[0-9]")){
            if(fresh||current.equals("0")) current=k; else if(current.length()<15) current+=k;
            fresh=false;
        }else if(k.equals(".")){
            if(fresh){current="0.";fresh=false;}else if(!current.contains("."))current+=".";
        }else if(k.equals("AC")){
            current="0";stored=0;operator="";fresh=true;
        }else if(k.equals("⌫")){
            if(!fresh&&current.length()>1)current=current.substring(0,current.length()-1);else current="0";
        }else if(k.equals("±")){
            if(!current.equals("0"))current=current.startsWith("-")?current.substring(1):"-"+current;
        }else if(k.equals("%")){
            current=fmt(Double.parseDouble(current)/100.0);fresh=true;
        }else if(k.matches("[÷×−+]")){
            stored=Double.parseDouble(current);operator=k;fresh=true;
        }else if(k.equals("=")&&!operator.isEmpty()){
            double x=Double.parseDouble(current), result;
            switch(operator){
                case "+":result=stored+x;break; case "−":result=stored-x;break;
                case "×":result=stored*x;break;
                case "÷":if(x==0){current="Ошибка";operator="";fresh=true;show();return;}result=stored/x;break;
                default:return;
            }
            current=fmt(result);operator="";fresh=true;
        }
        show();
    }
}
