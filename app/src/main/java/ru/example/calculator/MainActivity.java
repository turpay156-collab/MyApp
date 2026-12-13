package ru.example.calculator;

import android.app.*;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.*;
import org.json.*;
import java.text.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG=Color.rgb(12,18,31), PANEL=Color.rgb(23,32,49), MUTED=Color.rgb(151,166,188), WHITE=Color.WHITE, GREEN=Color.rgb(46,211,154), RED=Color.rgb(255,112,112), BLUE=Color.rgb(91,150,255);
    private SharedPreferences prefs;
    private JSONArray transactions;
    private LinearLayout root, content, list;
    private long budget=1800;
    private String currency="€";

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        prefs=getSharedPreferences("fintrack",MODE_PRIVATE);
        budget=prefs.getLong("budget",1800);
        try{transactions=new JSONArray(prefs.getString("transactions","[]"));}catch(Exception e){transactions=new JSONArray();}
        build();
    }
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius*getResources().getDisplayMetrics().density); return d;
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void pad(View v,int a){v.setPadding(dp(a),dp(a),dp(a),dp(a));}
    private void save(){prefs.edit().putString("transactions",transactions.toString()).putLong("budget",budget).apply();}
    private double amount(JSONObject o){return o.optDouble("amount",0);}
    private String money(double n){return String.format(Locale.GERMANY,"%,.2f",n)+currency;}
    private boolean thisMonth(JSONObject o){
        Calendar c=Calendar.getInstance(); Calendar x=Calendar.getInstance(); x.setTimeInMillis(o.optLong("date"));
        return c.get(Calendar.YEAR)==x.get(Calendar.YEAR)&&c.get(Calendar.MONTH)==x.get(Calendar.MONTH);
    }
    private double total(boolean income, boolean monthOnly){
        double v=0; for(int i=0;i<transactions.length();i++){JSONObject o=transactions.optJSONObject(i);if(o!=null&&o.optBoolean("income")==income&&(!monthOnly||thisMonth(o)))v+=amount(o);}return v;
    }
    private void build(){
        root=vertical(); root.setBackgroundColor(BG);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        content=vertical(); content.setPadding(dp(20),dp(18),dp(20),dp(28));
        scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar=horizontal(); bar.setPadding(dp(20),dp(12),dp(20),dp(16));
        TextView brand=text("◈  FinTrack",22,WHITE,true); bar.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView local=text("●  ЛОКАЛЬНО",10,GREEN,true); bar.addView(local); root.addView(bar);
        setContentView(root); render();
    }
    private void section(String s){TextView t=text(s,17,WHITE,true); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(22),0,dp(10));content.addView(t,p);}
    private void card(View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(12));v.setBackground(shape(PANEL,18));pad(v,17);content.addView(v,p);}
    private void render(){
        content.removeAllViews();
        TextView hello=text("ТВОИ ФИНАНСЫ",11,MUTED,true);content.addView(hello);
        LinearLayout balance=vertical();pad(balance,20);balance.setBackground(shape(Color.rgb(32,54,83),22));
        TextView cap=text("Общий баланс",14,Color.rgb(205,219,239),false);balance.addView(cap);
        TextView val=text(money(total(true,false)-total(false,false)),34,WHITE,true);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-1,-2);vp.setMargins(0,dp(8),0,dp(16));balance.addView(val,vp);
        LinearLayout stats=horizontal();
        stat(stats,"↑ Доходы",money(total(true,true)),GREEN);stat(stats,"↓ Расходы",money(total(false,true)),RED);
        balance.addView(stats);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,-2);bp.setMargins(0,dp(18),0,0);content.addView(balance,bp);
        LinearLayout actions=horizontal();actions.setPadding(0,dp(16),0,0);
        Button inc=actionButton("+ Доход",GREEN,Color.rgb(9,35,31));Button exp=actionButton("− Расход",RED,Color.rgb(48,24,31));
        actions.addView(inc,new LinearLayout.LayoutParams(0,dp(52),1));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(0,dp(52),1);ep.setMargins(dp(10),0,0,0);actions.addView(exp,ep);
        content.addView(actions);inc.setOnClickListener(v->addDialog(true));exp.setOnClickListener(v->addDialog(false));
        section("Бюджет на этот месяц");
        LinearLayout budgetCard=vertical();pad(budgetCard,17);budgetCard.setBackground(shape(PANEL,18));
        LinearLayout row=horizontal();row.addView(text("Потрачено",14,MUTED,false),new LinearLayout.LayoutParams(0,-2,1));
        TextView edit=text("ИЗМЕНИТЬ",11,BLUE,true);row.addView(edit);edit.setOnClickListener(v->budgetDialog());budgetCard.addView(row);
        double spent=total(false,true);TextView amount=text(money(spent)+" / "+money(budget),21,WHITE,true);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.setMargins(0,dp(10),0,dp(12));budgetCard.addView(amount,ap);
        ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgress((int)Math.min(100,budget<=0?0:spent/budget*100));progress.setProgressTintList(android.content.res.ColorStateList.valueOf(spent>budget?RED:GREEN));progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(51,64,83)));budgetCard.addView(progress,new LinearLayout.LayoutParams(-1,dp(7)));
        TextView remain=text(spent>budget?"Лимит превышен на "+money(spent-budget):"Осталось "+money(budget-spent),12,spent>budget?RED:MUTED,false);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,dp(10),0,0);budgetCard.addView(remain,rp);card(budgetCard);
        section("Расходы по категориям");
        addCategoryBars();
        LinearLayout title=horizontal();TextView recent=text("Последние операции",17,WHITE,true);title.addView(recent,new LinearLayout.LayoutParams(0,-2,1));TextView count=text("ВСЕГО "+transactions.length(),10,MUTED,true);title.addView(count);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.setMargins(0,dp(22),0,dp(10));content.addView(title,tp);
        list=vertical();content.addView(list);addTransactions();
        TextView foot=text("Данные хранятся только на этом устройстве.",11,MUTED,false);foot.setGravity(Gravity.CENTER);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.setMargins(0,dp(24),0,0);content.addView(foot,fp);
    }
    private void stat(LinearLayout parent,String label,String value,int color){
        LinearLayout box=vertical();TextView l=text(label,12,Color.rgb(205,219,239),false);box.addView(l);TextView v=text(value,17,color,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(5),0,0);box.addView(v,p);parent.addView(box,new LinearLayout.LayoutParams(0,-2,1));
    }
    private Button actionButton(String s,int bg,int fg){Button b=new Button(this);b.setText(s);b.setTextSize(15);b.setAllCaps(false);b.setTypeface(null,Typeface.BOLD);b.setTextColor(fg);b.setBackground(shape(bg,14));return b;}
    private void addCategoryBars(){
        String[] cats={"Еда","Транспорт","Дом","Покупки","Здоровье","Другое"};
        double[] sums=new double[cats.length];double max=0;
        for(int i=0;i<transactions.length();i++){JSONObject o=transactions.optJSONObject(i);if(o==null||o.optBoolean("income")||!thisMonth(o))continue;String c=o.optString("category");for(int k=0;k<cats.length;k++)if(c.equals(cats[k]))sums[k]+=amount(o);}
        for(double x:sums)max=Math.max(max,x);
        boolean any=max>0;
        if(!any){TextView empty=text("Пока нет расходов. Добавь первую операцию.",13,MUTED,false);card(empty);return;}
        for(int i=0;i<cats.length;i++)if(sums[i]>0){
            LinearLayout box=vertical();LinearLayout r=horizontal();r.addView(text(cats[i],13,WHITE,false),new LinearLayout.LayoutParams(0,-2,1));r.addView(text(money(sums[i]),13,MUTED,true));box.addView(r);
            ProgressBar p=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);p.setMax(100);p.setProgress((int)(sums[i]/max*100));p.setProgressTintList(android.content.res.ColorStateList.valueOf(BLUE));p.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(51,64,83)));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(6));pp.setMargins(0,dp(7),0,dp(11));box.addView(p,pp);content.addView(box);
        }
    }
    private void addTransactions(){
        if(transactions.length()==0){TextView e=text("Здесь появятся твои доходы и расходы.",13,MUTED,false);card(e);return;}
        for(int i=transactions.length()-1;i>=0&&i>=transactions.length()-20;i--){
            final int index=i;JSONObject o=transactions.optJSONObject(i);if(o==null)continue;
            LinearLayout row=horizontal();pad(row,13);row.setBackground(shape(PANEL,15));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,0,0,dp(8));list.addView(row,p);
            TextView dot=text(o.optBoolean("income")?"↗":"↘",20,o.optBoolean("income")?GREEN:RED,true);dot.setGravity(Gravity.CENTER);dot.setBackground(shape(Color.rgb(39,51,70),13));row.addView(dot,new LinearLayout.LayoutParams(dp(42),dp(42)));
            LinearLayout info=vertical();TextView name=text(o.optString("category"),14,WHITE,true);info.addView(name);TextView note=text(o.optString("note","Операция"),11,MUTED,false);info.addView(note);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,-2,1);ip.setMargins(dp(12),0,0,0);row.addView(info,ip);
            TextView val=text((o.optBoolean("income")?"+":"−")+money(amount(o)),14,o.optBoolean("income")?GREEN:RED,true);row.addView(val);
            row.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle("Удалить операцию?").setMessage("Операция будет удалена из истории.").setNegativeButton("Отмена",null).setPositiveButton("Удалить",(d,w)->{JSONArray n=new JSONArray();for(int k=0;k<transactions.length();k++)if(k!=index)n.put(transactions.opt(k));transactions=n;save();render();}).show();return true;});
        }
    }
    private void addDialog(boolean income){
        LinearLayout form=vertical();form.setPadding(dp(8),dp(8),dp(8),0);
        EditText amountField=new EditText(this);amountField.setHint("Сумма, например 25,50");amountField.setInputType(8194);form.addView(amountField);
        String[] categories=income?new String[]{"Зарплата","Подарок","Подработка","Другое"}:new String[]{"Еда","Транспорт","Дом","Покупки","Здоровье","Развлечения","Другое"};
        Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,categories));form.addView(spinner);
        EditText note=new EditText(this);note.setHint("Комментарий (необязательно)");form.addView(note);
        new AlertDialog.Builder(this).setTitle(income?"Новый доход":"Новый расход").setView(form).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{
            try{String raw=amountField.getText().toString().trim().replace(',','.');double a=Double.parseDouble(raw);if(a<=0||Double.isNaN(a)||Double.isInfinite(a))throw new Exception();
                JSONObject o=new JSONObject();o.put("amount",a);o.put("income",income);o.put("category",spinner.getSelectedItem().toString());o.put("note",note.getText().toString().trim().isEmpty()?(income?"Доход":"Расход"):note.getText().toString().trim());o.put("date",System.currentTimeMillis());transactions.put(o);save();render();
            }catch(Exception e){Toast.makeText(this,"Введи корректную сумму больше нуля",Toast.LENGTH_LONG).show();}
        }).show();
    }
    private void budgetDialog(){
        EditText input=new EditText(this);input.setInputType(8194);input.setText(String.valueOf(budget));input.setHint("Месячный лимит (€)");
        new AlertDialog.Builder(this).setTitle("Месячный бюджет").setMessage("Укажи сумму, которую планируешь потратить за месяц.").setView(input).setNegativeButton("Отмена",null).setPositiveButton("Сохранить",(d,w)->{try{double x=Double.parseDouble(input.getText().toString().trim().replace(',','.'));if(x<=0)throw new Exception();budget=(long)x;save();render();}catch(Exception e){Toast.makeText(this,"Введи корректную сумму",Toast.LENGTH_SHORT).show();}}).show();
    }
}
