package com.example.quan_ly_chi_tieu.ui;
import android.content.Context;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.quan_ly_chi_tieu.R;
import java.util.*;
final class Ui {
    static <T> void spinner(Spinner view,List<T> values){
        ArrayAdapter<T> adapter=new ArrayAdapter<>(view.getContext(),android.R.layout.simple_spinner_item,values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);view.setAdapter(adapter);
    }
    static void change(Spinner view,Runnable action){view.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
        public void onItemSelected(AdapterView<?> parent,View v,int position,long id){action.run();}
        public void onNothingSelected(AdapterView<?> parent){}
    });}
    static EditText field(Context context,LinearLayout parent,String hint,String value,boolean number){
        com.google.android.material.textfield.TextInputLayout box=new com.google.android.material.textfield.TextInputLayout(context);box.setHint(hint);
        EditText field=new com.google.android.material.textfield.TextInputEditText(context);
        field.setSingleLine(true);field.setText(value);
        if(number){
            field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            field.addTextChangedListener(new android.text.TextWatcher(){
                public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                public void onTextChanged(CharSequence s,int start,int before,int count){}
                public void afterTextChanged(android.text.Editable s){
                    String formatted=com.example.quan_ly_chi_tieu.domain.Money.formatInput(s.toString());
                    if(!formatted.isEmpty())box.setHelperText("Số tiền: "+formatted);else box.setHelperText(null);
                }
            });
        }
        box.addView(field);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=parent.getChildCount()==0?0:(int)(16*context.getResources().getDisplayMetrics().density);parent.addView(box,lp);return field;
    }
    static LinearLayout form(Context context){LinearLayout form=new LinearLayout(context);form.setOrientation(LinearLayout.VERTICAL);int pad=(int)(24*context.getResources().getDisplayMetrics().density);form.setPadding(pad,(int)(12*context.getResources().getDisplayMetrics().density),pad,8);return form;}
    static Spinner choice(Context context,LinearLayout parent,String label,String[] labels){
        float d=context.getResources().getDisplayMetrics().density;
        TextView title=new TextView(context);title.setText(label);title.setTextSize(13);title.setTextColor(androidx.core.content.ContextCompat.getColor(context,R.color.muted));
        LinearLayout.LayoutParams titleParams=new LinearLayout.LayoutParams(-1,-2);titleParams.topMargin=(int)(16*d);titleParams.bottomMargin=(int)(6*d);parent.addView(title,titleParams);
        FrameLayout box=new FrameLayout(context);box.setBackgroundResource(R.drawable.bg_field);
        Spinner spinner=new Spinner(context);spinner.setBackground(null);spinner.setPadding((int)(8*d),0,(int)(36*d),0);
        box.addView(spinner,new FrameLayout.LayoutParams(-1,(int)(52*d)));
        ImageView chevron=new ImageView(context);chevron.setImageResource(R.drawable.ic_chevron_down);chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams chevronParams=new FrameLayout.LayoutParams((int)(20*d),(int)(20*d),android.view.Gravity.END|android.view.Gravity.CENTER_VERTICAL);chevronParams.setMarginEnd((int)(14*d));box.addView(chevron,chevronParams);
        parent.addView(box,new LinearLayout.LayoutParams(-1,-2));spinner(spinner,Arrays.asList(labels));return spinner;
    }
    static void error(Context context,Exception error){Toast.makeText(context,error.getMessage(),Toast.LENGTH_LONG).show();}
    static final int NEUTRAL=0,INCOME=1,EXPENSE=2,TRANSFER=3,REFUND=4;
    static final class Row {
        final String title,detail,amount;final int tone;final Runnable click;
        Row(String title,String detail,Runnable click){this(title,null,detail,NEUTRAL,click);}
        Row(String title,String amount,String detail,int tone,Runnable click){this.title=title;this.amount=amount;this.detail=detail;this.tone=tone;this.click=click;}
    }
    static int tone(Context context,int tone){
        int res=tone==INCOME?R.color.income:tone==EXPENSE?R.color.expense:tone==TRANSFER?R.color.transfer:tone==REFUND?R.color.refund:R.color.outline;
        return androidx.core.content.ContextCompat.getColor(context,res);
    }
    static final class Rows extends RecyclerView.Adapter<Rows.Holder>{
        private List<Row> values=new ArrayList<>();
        void submit(List<Row> rows){values=rows;notifyDataSetChanged();}
        @NonNull public Holder onCreateViewHolder(@NonNull ViewGroup parent,int type){return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_row,parent,false));}
        public void onBindViewHolder(@NonNull Holder h,int position){Row row=values.get(position);h.title.setText(row.title);h.detail.setText(row.detail);h.detail.setVisibility(row.detail==null||row.detail.isEmpty()?View.GONE:View.VISIBLE);
            int color=tone(h.itemView.getContext(),row.tone);h.bar.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
            h.amount.setVisibility(row.amount==null?View.GONE:View.VISIBLE);h.amount.setText(row.amount);h.amount.setTextColor(row.tone==NEUTRAL?androidx.core.content.ContextCompat.getColor(h.itemView.getContext(),R.color.ink):color);h.itemView.setOnClickListener(row.click==null?null:v->row.click.run());h.itemView.setClickable(row.click!=null);}
        public int getItemCount(){return values.size();}
        static final class Holder extends RecyclerView.ViewHolder{
            final TextView title,detail,amount;final View bar;
            Holder(View v){super(v);title=v.findViewById(R.id.row_title);detail=v.findViewById(R.id.row_detail);amount=v.findViewById(R.id.row_amount);bar=v.findViewById(R.id.row_tone);}
        }
    }
}
