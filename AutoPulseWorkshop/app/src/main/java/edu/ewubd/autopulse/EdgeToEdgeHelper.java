package edu.ewubd.autopulse;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class EdgeToEdgeHelper {

    private static final String TAG_STATUS_SPACER = "autopulse_status_spacer";

    public static void applyInsets(AppCompatActivity activity) {
        EdgeToEdge.enable(
                activity,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.light(Color.parseColor("#F1F5F9"), Color.parseColor("#F1F5F9"))
        );

        ViewGroup content = activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;
        View root = content.getChildAt(0);
        if (!(root instanceof LinearLayout)) return;

        LinearLayout rootLayout = (LinearLayout) root;

        View existingSpacer = rootLayout.findViewWithTag(TAG_STATUS_SPACER);
        final View statusSpacer;
        if (existingSpacer != null) {
            statusSpacer = existingSpacer;
        } else {
            statusSpacer = new View(activity);
            statusSpacer.setTag(TAG_STATUS_SPACER);
            statusSpacer.setBackgroundColor(ContextCompat.getColor(activity, R.color.navy_primary));
            LinearLayout.LayoutParams spacerLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0);
            rootLayout.addView(statusSpacer, 0, spacerLp);
        }

        final int rootBaseLeft = rootLayout.getPaddingLeft();
        final int rootBaseTop = rootLayout.getPaddingTop();
        final int rootBaseRight = rootLayout.getPaddingRight();
        final int rootBaseBottom = rootLayout.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, windowInsets) -> {
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());

            ViewGroup.LayoutParams lp = statusSpacer.getLayoutParams();
            if (lp.height != sys.top) {
                lp.height = sys.top;
                statusSpacer.setLayoutParams(lp);
            }

            int bottomPad = Math.max(sys.bottom, ime.bottom);
            v.setPadding(
                    rootBaseLeft + sys.left,
                    rootBaseTop,
                    rootBaseRight + sys.right,
                    rootBaseBottom + bottomPad
            );
            return WindowInsetsCompat.CONSUMED;
        });

        ViewCompat.requestApplyInsets(rootLayout);
    }
}
