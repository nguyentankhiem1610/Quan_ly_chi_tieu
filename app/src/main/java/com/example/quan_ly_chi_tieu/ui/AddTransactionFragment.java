package com.example.quan_ly_chi_tieu.ui;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.quan_ly_chi_tieu.R;
import com.example.quan_ly_chi_tieu.data.*;
import com.example.quan_ly_chi_tieu.domain.Money;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.time.*;
import java.util.*;
public class AddTransactionFragment extends Fragment {
    private ExpenseViewModel vm;
    private Spinner type,wallet,category,target;
    private EditText amount,note;
    private AutoCompleteTextView person;
    private View categoryBox,targetBox,personBox;
    private Button date,save;
    private LocalDate selected=LocalDate.now();
    private List<Category> categories=new ArrayList<>();
    private List<QuickTemplate> templates=new ArrayList<>();
    private final String[] types={"EXPENSE","INCOME","REFUND","TRANSFER"};
    private int saveVersion;
    public AddTransactionFragment(){super(R.layout.fragment_add_transaction);}
    @Override public void onViewCreated(@NonNull View view,@Nullable Bundle state){
        vm=new ViewModelProvider(requireActivity()).get(ExpenseViewModel.class);
        type=view.findViewById(R.id.transaction_type);wallet=view.findViewById(R.id.wallet);category=view.findViewById(R.id.category);target=view.findViewById(R.id.target_wallet);
        amount=view.findViewById(R.id.amount);note=view.findViewById(R.id.note);person=view.findViewById(R.id.person);
        categoryBox=view.findViewById(R.id.category_box);targetBox=view.findViewById(R.id.target_box);personBox=view.findViewById(R.id.person_box);
        date=view.findViewById(R.id.date);save=view.findViewById(R.id.save);
        amount.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable s){
                String formatted=Money.formatInput(s.toString());
                View parent=(View)amount.getParent().getParent();
                if(parent instanceof com.google.android.material.textfield.TextInputLayout){
                    ((com.google.android.material.textfield.TextInputLayout)parent).setHelperText(formatted.isEmpty()?"Nhập bằng đồng, ví dụ 45.000 hoặc 100.000.000":"Số tiền: "+formatted);
                }
            }
        });
        if(state!=null)selected=LocalDate.parse(state.getString("date",LocalDate.now().toString()));
        date.setText("Ngày: "+selected);date.setOnClickListener(v->{DatePickerDialog picker=new DatePickerDialog(requireContext(),(p,y,m,d)->{selected=LocalDate.of(y,m+1,d);date.setText("Ngày: "+selected);},selected.getYear(),selected.getMonthValue()-1,selected.getDayOfMonth());picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();});
        Ui.spinner(type,Arrays.asList("Khoản chi","Khoản thu","Lưu hoàn / Cho mượn","Chuyển giữa các túi"));
        Ui.change(type,()->filterCategories(null));
        vm.wallets.observe(getViewLifecycleOwner(),list->{
            Long source=wallet.getSelectedItem() instanceof Wallet?((Wallet)wallet.getSelectedItem()).id:null;
            Long dest=target.getSelectedItem() instanceof Wallet?((Wallet)target.getSelectedItem()).id:null;
            Ui.spinner(wallet,list);Ui.spinner(target,list);selectWallet(wallet,source);selectWallet(target,dest);
            view.findViewById(R.id.no_wallet).setVisibility(list.isEmpty()?View.VISIBLE:View.GONE);
        });
        vm.categories.observe(getViewLifecycleOwner(),list->{categories=list;filterCategories(null);});
        vm.templates.observe(getViewLifecycleOwner(),list->templates=list);
        vm.people.observe(getViewLifecycleOwner(),list->person.setAdapter(new ArrayAdapter<>(requireContext(),android.R.layout.simple_dropdown_item_1line,list)));
        Button bankBtn=view.findViewById(R.id.bank_notifications_btn);
        vm.pendingNotifications.observe(getViewLifecycleOwner(),list->{
            boolean granted=BankNotificationDialogHelper.isPermissionGranted(requireContext());
            if(!granted){
                bankBtn.setVisibility(View.VISIBLE);
                bankBtn.setText("⚙️ Cấp quyền đọc thông báo ngân hàng");
                bankBtn.setOnClickListener(v->BankNotificationDialogHelper.openPermissionSettings(requireContext()));
            }else if(list!=null&&!list.isEmpty()){
                bankBtn.setVisibility(View.VISIBLE);
                bankBtn.setText("📩 "+list.size()+" thông báo ngân hàng mới");
                bankBtn.setOnClickListener(v->{
                    List<Wallet> currentWallets=vm.wallets.getValue()!=null?vm.wallets.getValue():Collections.emptyList();
                    BankNotificationDialogHelper.showNotificationsDialog(requireContext(),vm,list,currentWallets,categories);
                });
            }else{
                bankBtn.setVisibility(View.GONE);
            }
        });
        view.findViewById(R.id.quick_fill).setOnClickListener(v->chooseTemplate(false));
        view.findViewById(R.id.delete_template).setOnClickListener(v->chooseTemplate(true));
        view.findViewById(R.id.save_template).setOnClickListener(v->{try{
            Category c=(Category)category.getSelectedItem();String code=types[type.getSelectedItemPosition()];
            if(c==null||(!code.equals("EXPENSE")&&!code.equals("INCOME")))throw new IllegalArgumentException("Chọn khoản thu/chi và danh mục trước khi lưu mẫu.");
            QuickTemplate t=new QuickTemplate();t.categoryId=c.id;t.type=code;t.title=note.getText().toString();t.defaultAmount=Money.parse(amount.getText().toString(),false);vm.template(t);
        }catch(Exception e){Ui.error(requireContext(),e);}});
        save.setOnClickListener(v->{try{
            Wallet w=(Wallet)wallet.getSelectedItem();if(w==null)throw new IllegalArgumentException("Hãy tạo túi tiền trước.");
            Transaction t=new Transaction();t.walletId=w.id;t.type=types[type.getSelectedItemPosition()];t.amount=Money.parse(amount.getText().toString(),false);
            t.note=note.getText().toString();t.personName=person.getText().toString();
            Category c=(Category)category.getSelectedItem();t.categoryId=c==null?null:c.id;
            Wallet dest=(Wallet)target.getSelectedItem();t.toWalletId=dest==null?null:dest.id;
            t.timestamp=selected.equals(LocalDate.now())?System.currentTimeMillis():selected.atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();vm.record(t);
        }catch(Exception e){Ui.error(requireContext(),e);}});
        vm.busy.observe(getViewLifecycleOwner(),busy->save.setEnabled(!busy));
        saveVersion=vm.saved.getValue();
        vm.saved.observe(getViewLifecycleOwner(),version->{if(version>saveVersion){amount.setText("");note.setText("");person.setText("");saveVersion=version;}});
    }
    private void selectWallet(Spinner spinner,Long id){if(id!=null)for(int i=0;i<spinner.getCount();i++)if(((Wallet)spinner.getItemAtPosition(i)).id==id)spinner.setSelection(i);}
    private void filterCategories(Long requested){
        String code=types[Math.max(0,type.getSelectedItemPosition())];
        Long previous=requested!=null?requested:category.getSelectedItem() instanceof Category?((Category)category.getSelectedItem()).id:null;
        List<Category> filtered=new ArrayList<>();for(Category c:categories)if(c.type.equals(code))filtered.add(c);
        Ui.spinner(category,filtered);if(previous!=null)for(int i=0;i<filtered.size();i++)if(filtered.get(i).id==previous)category.setSelection(i);
        categoryBox.setVisibility(code.equals("INCOME")||code.equals("EXPENSE")?View.VISIBLE:View.GONE);
        targetBox.setVisibility(code.equals("TRANSFER")?View.VISIBLE:View.GONE);personBox.setVisibility(code.equals("REFUND")?View.VISIBLE:View.GONE);
    }
    private void chooseTemplate(boolean delete){
        if(templates.isEmpty()){Toast.makeText(requireContext(),"Chưa có mẫu.",Toast.LENGTH_SHORT).show();return;}
        String[] labels=new String[templates.size()];for(int i=0;i<labels.length;i++)labels[i]=templates.get(i).title+" · "+Money.format(templates.get(i).defaultAmount);
        new MaterialAlertDialogBuilder(requireContext()).setTitle(delete?"Xóa mẫu nhập nhanh":"Chọn mẫu").setItems(labels,(dialog,index)->{
            QuickTemplate t=templates.get(index);if(delete){vm.deleteTemplate(t.id);return;}
            type.setSelection(t.type.equals("INCOME")?1:0);
            type.post(()->{if(getView()!=null){filterCategories(t.categoryId);amount.setText(String.valueOf(t.defaultAmount));note.setText(t.title);}});
        }).show();
    }
    @Override public void onSaveInstanceState(@NonNull Bundle out){super.onSaveInstanceState(out);out.putString("date",selected.toString());}
}
