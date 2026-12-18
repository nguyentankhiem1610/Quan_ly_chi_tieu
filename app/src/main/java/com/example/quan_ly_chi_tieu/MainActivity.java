package com.example.quan_ly_chi_tieu;
import android.os.Bundle;
import android.view.View;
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
        ViewPager2 pager=findViewById(R.id.pager);
        BottomNavigationView nav=findViewById(R.id.navigation);
        View divider=findViewById(R.id.navigation_divider);
        // The root owns all safe-area padding. Do not pass handled insets on to
        // Material navigation: a child applying them again can collapse the form.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main),(view,insets)->{
            Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets keyboard=insets.getInsets(WindowInsetsCompat.Type.ime());
            boolean typing=insets.isVisible(WindowInsetsCompat.Type.ime());
            nav.setVisibility(typing?View.GONE:View.VISIBLE);
            divider.setVisibility(typing?View.GONE:View.VISIBLE);
            view.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,keyboard.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(findViewById(R.id.main));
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
