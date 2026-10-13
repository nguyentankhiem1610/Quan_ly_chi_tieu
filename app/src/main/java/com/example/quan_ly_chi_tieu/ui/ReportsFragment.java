package com.example.quan_ly_chi_tieu.ui;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.example.quan_ly_chi_tieu.R;
import com.example.quan_ly_chi_tieu.data.*;
import com.example.quan_ly_chi_tieu.domain.Money;
import com.example.quan_ly_chi_tieu.domain.Period;
import com.github.mikephil.charting.charts.*;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.*;
import com.github.mikephil.charting.formatter.*;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ReportsFragment extends Fragment {
    private ExpenseViewModel vm;
    private Ui.Rows rows,pending;
    private TextView totals,periodLabel,categoryDetail,statIncome,statExpense,statNet;
    private PieChart pie;
    private BarChart bar;
    private List<Wallet> wallets=new ArrayList<>();
    private List<TransactionRow> transactions=new ArrayList<>();
    public ReportsFragment(){super(R.layout.fragment_reports);}
    @Override public void onViewCreated(@NonNull View view,@Nullable Bundle state){
        vm=new ViewModelProvider(requireActivity()).get(ExpenseViewModel.class);
        totals=view.findViewById(R.id.totals);periodLabel=view.findViewById(R.id.period_label);categoryDetail=view.findViewById(R.id.category_detail);
        statIncome=view.findViewById(R.id.stat_income);statExpense=view.findViewById(R.id.stat_expense);statNet=view.findViewById(R.id.stat_net);
        pie=view.findViewById(R.id.pie_chart);bar=view.findViewById(R.id.bar_chart);
        pie.getDescription().setEnabled(false);pie.setNoDataText("Chưa có khoản chi trong kỳ");pie.setCenterText("Chi tiêu");pie.setCenterTextSize(15f);pie.setHoleRadius(58f);pie.setTransparentCircleRadius(62f);pie.setTransparentCircleColor(Color.TRANSPARENT);pie.setDrawEntryLabels(false);pie.getLegend().setWordWrapEnabled(true);
        bar.getDescription().setEnabled(false);bar.setNoDataText("Chưa có dữ liệu");bar.getAxisRight().setEnabled(false);bar.getAxisLeft().setAxisMinimum(0);bar.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);bar.getXAxis().setGranularity(1f);
        int textColor=com.google.android.material.color.MaterialColors.getColor(view,com.google.android.material.R.attr.colorOnSurface);
        pie.getLegend().setTextColor(textColor);pie.setCenterTextColor(textColor);pie.setHoleColor(com.google.android.material.color.MaterialColors.getColor(view,com.google.android.material.R.attr.colorSurface));
        int muted=androidx.core.content.ContextCompat.getColor(requireContext(),R.color.muted),line=androidx.core.content.ContextCompat.getColor(requireContext(),R.color.outline);
        bar.getLegend().setTextColor(textColor);bar.getXAxis().setTextColor(muted);bar.getAxisLeft().setTextColor(muted);bar.getLegend().setTextSize(12f);
        bar.getXAxis().setDrawGridLines(false);bar.getXAxis().setAxisLineColor(line);bar.getAxisLeft().setDrawAxisLine(false);bar.getAxisLeft().setGridColor(line);bar.setDrawGridBackground(false);bar.setNoDataTextColor(muted);pie.setNoDataTextColor(muted);bar.setExtraBottomOffset(4f);
        rows=attach(view.findViewById(R.id.transactions));pending=attach(view.findViewById(R.id.pending));
        Spinner mode=view.findViewById(R.id.report_mode);Ui.spinner(mode,Arrays.asList("Hằng ngày","Hằng tuần","Hằng tháng"));mode.setSelection(vm.reportMode);
        Ui.change(mode,()->vm.selectPeriod(vm.selectedDate,mode.getSelectedItemPosition()));
        view.findViewById(R.id.choose_date).setOnClickListener(v->new DatePickerDialog(requireContext(),(p,y,m,d)->vm.selectPeriod(LocalDate.of(y,m+1,d),vm.reportMode),vm.selectedDate.getYear(),vm.selectedDate.getMonthValue()-1,vm.selectedDate.getDayOfMonth()).show());
        vm.balance.observe(getViewLifecycleOwner(),balance->((TextView)view.findViewById(R.id.total_balance)).setText(Money.format(balance)));
        vm.wallets.observe(getViewLifecycleOwner(),value->wallets=value);
        vm.period.observe(getViewLifecycleOwner(),p->{periodLabel.setText(p.first+" đến "+p.last.minusDays(1));});
        vm.rows.observe(getViewLifecycleOwner(),value->{transactions=value;renderTransactions();});
        vm.categoryTotals.observe(getViewLifecycleOwner(),this::renderPie);
        vm.pending.observe(getViewLifecycleOwner(),value->{List<Ui.Row> result=new ArrayList<>();long outstanding=0;for(TransactionRow row:value){outstanding=Math.addExact(outstanding,row.transaction.amount);result.add(row(row));}if(result.isEmpty())result.add(new Ui.Row("Không có khoản chờ hoàn","Mọi khoản cho mượn đã được nhận lại.",null));pending.submit(result);((TextView)view.findViewById(R.id.pending_total)).setText("Chờ hoàn (mọi thời điểm): "+Money.format(outstanding));});
    }
    private Ui.Rows attach(RecyclerView list){list.setLayoutManager(new LinearLayoutManager(requireContext()));list.setNestedScrollingEnabled(false);Ui.Rows adapter=new Ui.Rows();list.setAdapter(adapter);return adapter;}
    private Ui.Row row(TransactionRow r){
        Transaction t=r.transaction;String label=t.type.equals("EXPENSE")?"Chi":t.type.equals("INCOME")?"Thu":t.type.equals("TRANSFER")?"Chuyển tiền":"Lưu hoàn";
        int tone=t.type.equals("EXPENSE")?Ui.EXPENSE:t.type.equals("INCOME")?Ui.INCOME:t.type.equals("TRANSFER")?Ui.TRANSFER:Ui.REFUND;
        String title=r.categoryName!=null?r.categoryName:label;
        String amount=(t.type.equals("EXPENSE")?"−":t.type.equals("INCOME")?"+":"")+Money.format(t.amount);
        String detail=Instant.ofEpochMilli(t.timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))+" · "+r.walletName;
        if(r.toWalletName!=null)detail+=" → "+r.toWalletName;
        if(t.type.equals("REFUND"))detail+="\n"+t.personName+" · "+(t.refundStatus.equals("PENDING")?"Chờ hoàn — chạm để nhận tiền":"Đã hoàn vào "+r.returnedWalletName+" · "+Instant.ofEpochMilli(t.returnedAt).atZone(ZoneId.systemDefault()).toLocalDate());
        if(!t.note.isEmpty())detail+="\n"+t.note;
        return new Ui.Row(title,amount,detail,tone,t.type.equals("REFUND")&&t.refundStatus.equals("PENDING")?()->settle(t):null);
    }
    private void settle(Transaction t){
        if(wallets.isEmpty())return;
        String[] labels=new String[wallets.size()];for(int i=0;i<labels.length;i++)labels[i]=wallets.get(i).name;
        List<Wallet> choices=new ArrayList<>(wallets);
        new MaterialAlertDialogBuilder(requireContext()).setTitle("Nhận "+Money.format(t.amount)+" từ "+t.personName).setItems(labels,(d,index)->vm.settle(t.id,choices.get(index).id)).setNegativeButton("Hủy",null).show();
    }
    private void renderTransactions(){
        List<Ui.Row> result=new ArrayList<>();long income=0,expense=0;
        Period p=vm.period.getValue();long[] dailyIncome=new long[7],dailyExpense=new long[7];
        for(TransactionRow r:transactions){
            result.add(row(r));Transaction t=r.transaction;
            int day=(int)java.time.temporal.ChronoUnit.DAYS.between(p.first,Instant.ofEpochMilli(t.timestamp).atZone(ZoneId.systemDefault()).toLocalDate());
            if(t.type.equals("INCOME")){income=Math.addExact(income,t.amount);if(day>=0&&day<7)dailyIncome[day]=Math.addExact(dailyIncome[day],t.amount);}
            if(t.type.equals("EXPENSE")){expense=Math.addExact(expense,t.amount);if(day>=0&&day<7)dailyExpense[day]=Math.addExact(dailyExpense[day],t.amount);}
        }
        if(result.isEmpty())result.add(new Ui.Row("Chưa có giao dịch trong kỳ","Thêm giao dịch hoặc chọn thời gian khác.",null));rows.submit(result);
        statIncome.setText(Money.format(income));statExpense.setText(Money.format(expense));statNet.setText((income>=expense?"+":"−")+Money.format(Math.abs(income-expense)));
        String summary="";
        ArrayList<BarEntry> in=new ArrayList<>(),out=new ArrayList<>();List<String> labels=new ArrayList<>();
        if(vm.reportMode==1){for(int i=0;i<7;i++){in.add(new BarEntry(i-.18f,dailyIncome[i]/1000f));out.add(new BarEntry(i+.18f,dailyExpense[i]/1000f));String date=p.first.plusDays(i).format(DateTimeFormatter.ofPattern("dd/MM"));labels.add(date);summary+=(summary.isEmpty()?"":"\n")+date+": Thu "+Money.format(dailyIncome[i])+" · Chi "+Money.format(dailyExpense[i]);}}
        else{in.add(new BarEntry(-.18f,income/1000f));out.add(new BarEntry(.18f,expense/1000f));labels.add("Tổng kỳ");}
        totals.setText(summary);totals.setVisibility(summary.isEmpty()?View.GONE:View.VISIBLE);
        BarDataSet a=new BarDataSet(in,"Thu"),b=new BarDataSet(out,"Chi");a.setColor(Ui.tone(requireContext(),Ui.INCOME));b.setColor(Ui.tone(requireContext(),Ui.EXPENSE));a.setDrawValues(false);b.setDrawValues(false);
        BarData data=new BarData(a,b);data.setBarWidth(.32f);bar.setData(data);bar.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));bar.getXAxis().setAxisMinimum(-.5f);bar.getXAxis().setAxisMaximum(labels.size()-.5f);bar.getXAxis().setLabelCount(labels.size());bar.notifyDataSetChanged();bar.invalidate();
    }
    private void renderPie(List<CategoryTotal> values){
        if(values.isEmpty()){pie.clear();categoryDetail.setText("Chưa có chi tiêu theo danh mục.");return;}
        ArrayList<PieEntry> entries=new ArrayList<>();StringBuilder text=new StringBuilder();
        for(CategoryTotal c:values){entries.add(new PieEntry(c.total/1000f,c.name));text.append(c.name).append(": ").append(Money.format(c.total)).append('\n');}
        PieDataSet set=new PieDataSet(entries,"");set.setColors(Color.rgb(11,138,106),Color.rgb(224,128,58),Color.rgb(68,103,158),Color.rgb(194,65,93),Color.rgb(160,138,15),Color.rgb(125,91,166),Color.rgb(46,156,176),Color.rgb(112,120,128));set.setSliceSpace(2f);
        PieData data=new PieData(set);data.setValueFormatter(new PercentFormatter(pie));data.setValueTextSize(12f);data.setValueTextColor(Color.WHITE);pie.setUsePercentValues(true);pie.setData(data);pie.invalidate();categoryDetail.setText(text.toString());
    }
}
