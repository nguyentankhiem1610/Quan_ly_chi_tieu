package com.example.quan_ly_chi_tieu;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
@RunWith(AndroidJUnit4.class)
public class NavigationTest {
    @Test public void opensEveryTabAndRecreatesActivity(){
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
            onView(withId(R.id.nav_wallets)).perform(click());
            onView(withId(R.id.nav_categories)).perform(click());
            onView(withId(R.id.nav_reports)).perform(click());
            onView(withId(R.id.report_mode)).check(matches(isDisplayed()));
            scenario.recreate();
            onView(withId(R.id.nav_add)).perform(click());
            onView(withId(R.id.transaction_type)).check(matches(isDisplayed()));
        }
    }
}
