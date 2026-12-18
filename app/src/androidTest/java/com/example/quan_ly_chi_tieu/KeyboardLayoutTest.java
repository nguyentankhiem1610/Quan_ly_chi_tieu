package com.example.quan_ly_chi_tieu;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.concurrent.atomic.AtomicBoolean;
import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class KeyboardLayoutTest {
    @Test public void noteRemainsVisibleAndNavigationReturnsAfterKeyboardCloses() {
        try (ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)) {
            for(int attempt=0;attempt<2;attempt++) {
                onView(withId(R.id.note)).perform(scrollTo(),click());
                awaitKeyboard(scenario,true);
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                scenario.onActivity(activity->{
                    View root=activity.findViewById(R.id.main);
                    View pager=activity.findViewById(R.id.pager);
                    View note=activity.findViewById(R.id.note);
                    assertEquals(View.GONE,activity.findViewById(R.id.navigation).getVisibility());
                    assertEquals(root.getHeight()-root.getPaddingTop()-root.getPaddingBottom(),pager.getHeight());
                    Rect visible=new Rect();
                    assertTrue(note.getGlobalVisibleRect(visible));
                    assertTrue("Input should not collapse above keyboard",visible.height()>=note.getHeight()*0.9f);
                });
                onView(withId(R.id.note)).perform(replaceText("Keyboard layout check"));
                androidx.test.espresso.Espresso.closeSoftKeyboard();
                awaitKeyboard(scenario,false);
                scenario.onActivity(activity->assertEquals(View.VISIBLE,activity.findViewById(R.id.navigation).getVisibility()));
            }
        }
    }
    private void awaitKeyboard(ActivityScenario<MainActivity> scenario,boolean expected) {
        long deadline=SystemClock.uptimeMillis()+5000;
        AtomicBoolean ready=new AtomicBoolean();
        while(SystemClock.uptimeMillis()<deadline) {
            scenario.onActivity(activity->{
                WindowInsetsCompat insets=ViewCompat.getRootWindowInsets(activity.findViewById(R.id.main));
                ready.set(insets!=null&&insets.isVisible(WindowInsetsCompat.Type.ime())==expected);
            });
            if(ready.get())return;
            SystemClock.sleep(50);
        }
        fail("Keyboard visibility did not become "+expected);
    }
}
