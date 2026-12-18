package com.example.quan_ly_chi_tieu.ui;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.*;

public class ManagementFragment extends Fragment {
    private ExpenseViewModel vm;
    private boolean categoryMode;
    public ManagementFragment(){super(R.layout.fragment_management);}
    public static ManagementFragment create(boolean categories){ManagementFragment f=new ManagementFragment();Bundle b=new Bundle();b.putBoolean("categories",categories);f.setArguments(b);return f;}
    @Override public void onViewCreated(@NonNull View view,@Nullable Bundle state){
        categoryMode=requireArguments().getBoolean("categories");vm=new ViewModelProvider(requireActivity()).get(ExpenseViewModel.class);
        ((TextView)view.findViewById(R.id.heading)).setText(categoryMode?"Danh mục":"Túi tiền của bạn");
        TextView summary=view.findViewById(R.id.summary);
        RecyclerView list=view.findViewById(R.id.list);list.setLayoutManager(new LinearLayoutManager(requireContext()));Ui.Rows adapter=new Ui.Rows();list.setAdapter(adapter);
        Button add=view.findViewById(R.id.add);add.setText(categoryMode?"Thêm danh mục":"Thêm túi tiền");add.setOnClickListener(v->{if(categoryMode)editCategory(null);else editWallet(null);});
        vm.busy.observe(getViewLifecycleOwner(),busy->add.setEnabled(!busy));
        if(categoryMode){
            summary.setText("Chạm vào bất kỳ danh mục nào để sửa tên, loại, biểu tượng hoặc xóa.");
            vm.categories.observe(getViewLifecycleOwner(),values->{List<Ui.Row> rows=new ArrayList<>();for(Category c:values)rows.add(new Ui.Row(c.name,null,(c.type.equals("EXPENSE")?"Chi tiêu":"Thu nhập")+" · "+c.iconName+(c.isDefault?" · Mặc định":" · Tùy chỉnh"),c.type.equals("EXPENSE")?Ui.EXPENSE:Ui.INCOME,()->editCategory(c)));adapter.submit(rows);});
        }else{
            view.findViewById(R.id.hero).setVisibility(View.VISIBLE);summary.setVisibility(View.GONE);
            vm.balance.observe(getViewLifecycleOwner(),value->((TextView)view.findViewById(R.id.hero_value)).setText(Money.format(value)));
            vm.wallets.observe(getViewLifecycleOwner(),values->{List<Ui.Row> rows=new ArrayList<>();for(Wallet w:values)rows.add(new Ui.Row(w.name,Money.format(w.balance),(w.type.equals("BANK")?"Ngân hàng":w.type.equals("CASH")?"Tiền mặt":"Khác")+" · Chạm để sửa",Ui.NEUTRAL,()->editWallet(w)));if(values.isEmpty())rows.add(new Ui.Row("Chưa có túi tiền","Thêm ngân hàng hoặc tiền mặt và nhập số dư ban đầu.",null));adapter.submit(rows);});
        }
    }
    private void editWallet(Wallet w){
        LinearLayout form=Ui.form(requireContext());
        EditText name=Ui.field(requireContext(),form,"Tên túi",w==null?"":w.name,false);
        Spinner type=Ui.choice(requireContext(),form,"Loại túi",new String[]{"Ngân hàng","Tiền mặt","Khác"});
        String[] codes={"BANK","CASH","OTHER"};if(w!=null)type.setSelection(Arrays.asList(codes).indexOf(w.type));
        EditText opening=Ui.field(requireContext(),form,w==null?"Số dư ban đầu (đồng)":"Số dư hiện tại",w==null?"0":String.valueOf(w.balance),true);opening.setEnabled(w==null);
        MaterialAlertDialogBuilder builder=new MaterialAlertDialogBuilder(requireContext()).setTitle(w==null?"Tạo túi tiền":"Sửa túi tiền").setView(form).setNegativeButton("Hủy",null).setPositiveButton("Lưu",null);
        if(w!=null)builder.setNeutralButton("Xóa",(d,which)->confirm("Xóa túi "+w.name+"?",()->vm.deleteWallet(w.id)));
        androidx.appcompat.app.AlertDialog dialog=builder.create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{try{
            String text=name.getText().toString().trim();if(text.isEmpty())throw new IllegalArgumentException("Nhập tên túi.");
            long initial=w==null?Money.parse(opening.getText().toString(),true):0;
            vm.wallet(w==null?0:w.id,text,codes[type.getSelectedItemPosition()],initial);dialog.dismiss();
        }catch(Exception e){Ui.error(requireContext(),e);}}));dialog.show();
    }
    private void editCategory(Category c){
        LinearLayout form=Ui.form(requireContext());
        EditText name=Ui.field(requireContext(),form,"Tên danh mục",c==null?"":c.name,false);
        Spinner type=Ui.choice(requireContext(),form,"Loại danh mục",new String[]{"Chi tiêu","Thu nhập"});if(c!=null)type.setSelection(c.type.equals("INCOME")?1:0);
        String[] iconLabels={"Ăn uống","Nhà ở & Sinh hoạt","Di chuyển & Phương tiện","Y tế & Sức khỏe","Học tập","Công nghệ & Thiết bị","Giải trí","Mua sắm & Trang phục","Hiếu hỷ & Mối quan hệ","Ngân hàng & Phí","Lương","Thưởng","Thu nhập khác","Khác","Danh mục"};
        String[] iconCodes={"restaurant","home","commute","health","school","computer","movie","shopping","people","bank","salary","gift","income","more","category"};
        Spinner iconChoice=Ui.choice(requireContext(),form,"Biểu tượng gợi ý",iconLabels);
        int defaultIndex=c==null?14:Arrays.asList(iconCodes).indexOf(c.iconName);
        if(defaultIndex>=0)iconChoice.setSelection(defaultIndex);
        EditText icon=Ui.field(requireContext(),form,"Tên biểu tượng tùy chỉnh",c==null?"category":c.iconName,false);
        Ui.change(iconChoice,()->{
            int pos=iconChoice.getSelectedItemPosition();
            if(pos>=0&&pos<iconCodes.length)icon.setText(iconCodes[pos]);
        });
        MaterialAlertDialogBuilder builder=new MaterialAlertDialogBuilder(requireContext()).setTitle(c==null?"Thêm danh mục":"Sửa danh mục").setView(form).setNegativeButton("Hủy",null).setPositiveButton("Lưu",null);
        if(c!=null)builder.setNeutralButton("Xóa",(d,which)->confirm("Xóa danh mục "+c.name+"?",()->vm.deleteCategory(c.id)));
        androidx.appcompat.app.AlertDialog dialog=builder.create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{
            String nameText=name.getText().toString().trim();
            String iconText=icon.getText().toString().trim();
            if(nameText.isEmpty()||iconText.isEmpty()){Ui.error(requireContext(),new IllegalArgumentException("Vui lòng nhập tên và biểu tượng."));return;}
            vm.category(c==null?0:c.id,nameText,type.getSelectedItemPosition()==0?"EXPENSE":"INCOME",iconText);dialog.dismiss();
        }));dialog.show();
    }
    private void confirm(String title,Runnable action){new MaterialAlertDialogBuilder(requireContext()).setTitle(title).setMessage("Không thể xóa danh mục hoặc túi tiền nếu đã có giao dịch liên quan.").setNegativeButton("Hủy",null).setPositiveButton("Xóa",(d,w)->action.run()).show();}
}
