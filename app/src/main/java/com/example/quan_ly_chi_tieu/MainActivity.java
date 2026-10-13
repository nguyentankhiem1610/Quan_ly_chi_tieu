package com.example.quan_ly_chi_tieu;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.*;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import com.example.quan_ly_chi_tieu.ui.*;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
public class MainActivity extends AppCompatActivity {
    private final int[] items={R.id.nav_add,R.id.nav_wallets,R.id.nav_reports,R.id.nav_categories};
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);EdgeToEdge.enable(this);setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),(view,insets)->{
            Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        ViewPager2 pager=findViewById(R.id.pager);
        BottomNavigationView nav=findViewById(R.id.navigation);
        pager.setAdapter(new FragmentStateAdapter(this){
            @Override public int getItemCount(){return 4;}
            @NonNull @Override public Fragment createFragment(int position){
                if(position==0)return new AddTransactionFragment();
                if(position==1)return ManagementFragment.create(false);
                if(position==2)return new ReportsFragment();
                return ManagementFragment.create(true);
            }
        });
        nav.setOnItemSelectedListener(item->{for(int i=0;i<items.length;i++)if(item.getItemId()==items[i])pager.setCurrentItem(i,false);return true;});
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback(){@Override public void onPageSelected(int p){nav.getMenu().findItem(items[p]).setChecked(true);}});
        ExpenseViewModel vm=new ViewModelProvider(this).get(ExpenseViewModel.class);
        vm.message.observe(this,message->{if(message!=null){Snackbar.make(findViewById(R.id.main),message,Snackbar.LENGTH_LONG).show();vm.message.setValue(null);}});
    }
}
