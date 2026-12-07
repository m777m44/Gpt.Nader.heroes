package com.nadir.agent;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

/** شاشة البداية: ربط GitHub واختيار الموديل */
final class OnboardingScreen {
    final View root;

    private final Activity act;
    private final Store s;
    private final MainActivity main;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private EditText tokenField;
    private TextView engineLabel, modelLabel;

    OnboardingScreen(Activity a, Store store, MainActivity m) {
        this.act = a;
        this.s = store;
        this.main = m;

        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = Ui.vbox(a);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.px(a, 22), Ui.px(a, 40), Ui.px(a, 22), Ui.px(a, 30));

        LinearLayout mark = new LinearLayout(a);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.grad(a, Theme.accent, Theme.accent2(), 26));
        mark.setLayoutParams(Ui.lp(Ui.px(a, 88), Ui.px(a, 88)));
        mark.addView(Ui.text(a, "م", 42f, 0xFFFFFFFF, Ui.xbold(a)));
        col.addView(mark);

        TextView name = Ui.text(a, "ندير", 34f, Theme.TEXT, Ui.xbold(a));
        LinearLayout.LayoutParams np = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        np.topMargin = Ui.px(a, 16);
        name.setLayoutParams(np);
        col.addView(name);

        TextView tag = Ui.text(a, "وكيل ذكي على هاتفك يشتغل على GitHub فعليًا:\nينشئ ريبو، يكتب كود، يشغّل Actions، وينزّل الـAPK.",
                14f, Theme.MUTED, Ui.regular(a));
        tag.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Ui.px(a, 8);
        tag.setLayoutParams(tp);
        col.addView(tag);

        col.addView(Ui.spacer(a, 26));

        // بطاقة الخطوة 1
        LinearLayout card1 = Ui.vbox(a);
        card1.setBackground(Ui.card(a, Theme.SURF, 22, Theme.STROKE));
        card1.setPadding(Ui.px(a, 16), Ui.px(a, 16), Ui.px(a, 16), Ui.px(a, 16));
        LinearLayout.LayoutParams c1p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        card1.setLayoutParams(c1p);

        LinearLayout step1 = Ui.hbox(a);
        step1.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = Ui.text(a, "1", 12f, 0xFFFFFFFF, Ui.bold(a));
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.grad(a, Theme.accent, Theme.accent2(), 10));
        badge.setLayoutParams(Ui.lp(Ui.px(a, 24), Ui.px(a, 24)));
        step1.addView(badge);
        TextView t1 = Ui.text(a, "  اربط حساب GitHub", 15f, Theme.TEXT, Ui.bold(a));
        step1.addView(t1);
        card1.addView(step1);
        card1.addView(Ui.spacer(a, 6));
        card1.addView(Ui.text(a, "توكن شخصي كلاسيكي بصلاحيات repo و workflow. بيتخزن على الجهاز بس.",
                12f, Theme.MUTED, Ui.regular(a)));
        card1.addView(Ui.spacer(a, 12));

        tokenField = new EditText(a);
        tokenField.setHint("ghp_…");
        tokenField.setText(s.token());
        tokenField.setHintTextColor(Theme.MUTED);
        tokenField.setTextColor(Theme.TEXT);
        tokenField.setTypeface(Ui.mono());
        tokenField.setTextSize(13f);
        tokenField.setSingleLine(true);
        tokenField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tokenField.setBackground(Ui.card(a, Theme.SURF2, 14, Theme.STROKE));
        tokenField.setPadding(Ui.px(a, 12), Ui.px(a, 11), Ui.px(a, 12), Ui.px(a, 11));
        card1.addView(tokenField);
        card1.addView(Ui.spacer(a, 10));

        LinearLayout openBtn = ghostButton("فتح صفحة التوكن في GitHub", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                            "https://github.com/settings/tokens/new?scopes=repo,workflow"
                                    + "&description=Nadir%20Native")));
                } catch (Throwable t) {
                    Toast.makeText(act, "مفيش متصفح", Toast.LENGTH_SHORT).show();
                }
            }
        });
        card1.addView(openBtn);
        col.addView(card1);

        col.addView(Ui.spacer(a, 12));

        // بطاقة الخطوة 2
        LinearLayout card2 = Ui.vbox(a);
        card2.setBackground(Ui.card(a, Theme.SURF, 22, Theme.STROKE));
        card2.setPadding(Ui.px(a, 16), Ui.px(a, 16), Ui.px(a, 16), Ui.px(a, 16));
        LinearLayout.LayoutParams c2p = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        card2.setLayoutParams(c2p);

        LinearLayout step2 = Ui.hbox(a);
        step2.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge2 = Ui.text(a, "2", 12f, 0xFFFFFFFF, Ui.bold(a));
        badge2.setGravity(Gravity.CENTER);
        badge2.setBackground(Ui.grad(a, Theme.accent, Theme.accent2(), 10));
        badge2.setLayoutParams(Ui.lp(Ui.px(a, 24), Ui.px(a, 24)));
        step2.addView(badge2);
        step2.addView(Ui.text(a, "  اختار الوكيل والموديل", 15f, Theme.TEXT, Ui.bold(a)));
        card2.addView(step2);
        card2.addView(Ui.spacer(a, 10));

        LinearLayout engineRow = pickRow("الوكيل", new View.OnClickListener() {
            public void onClick(View v) { chooseEngine(); }
        });
        engineLabel = (TextView) engineRow.getChildAt(0);
        engineLabel.setText(Engines.get(s.engine()).label);
        card2.addView(engineRow);
        card2.addView(Ui.spacer(a, 8));
        LinearLayout modelRow = pickRow("الموديل", new View.OnClickListener() {
            public void onClick(View v) { chooseModel(); }
        });
        modelLabel = (TextView) modelRow.getChildAt(0);
        modelLabel.setText(Engines.labelOf(s.engine(), s.engineModel()));
        card2.addView(modelRow);
        col.addView(card2);

        col.addView(Ui.spacer(a, 22));

        LinearLayout start = new LinearLayout(a);
        start.setGravity(Gravity.CENTER);
        start.setBackground(Ui.ripple(Ui.grad(a, Theme.accent, Theme.accent2(), 18), 0x44FFFFFF));
        start.setPadding(Ui.px(a, 18), Ui.px(a, 16), Ui.px(a, 18), Ui.px(a, 16));
        start.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        start.addView(Ui.text(a, "ابدأ مع ندير", 16f, 0xFFFFFFFF, Ui.bold(a)));
        start.setClickable(true);
        start.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { start(); }
        });
        col.addView(start);

        TextView note = Ui.text(a, "التوكن والمحادثة بيتخزّنوا على جهازك فقط. التطبيق مش بيتصل بأي سيرفر خاص بينا.",
                11f, Theme.MUTED, Ui.regular(a));
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ntp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ntp.topMargin = Ui.px(a, 14);
        note.setLayoutParams(ntp);
        col.addView(note);

        sv.addView(col);
        root = sv;
    }

    private LinearLayout ghostButton(String label, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(act);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.ripple(Ui.card(act, Theme.SURF2, 14, Theme.STROKE2), 0x33FFFFFF));
        b.setPadding(Ui.px(act, 12), Ui.px(act, 11), Ui.px(act, 12), Ui.px(act, 11));
        b.addView(Ui.text(act, label, 13f, Theme.TEXT2, Ui.medium(act)));
        b.setClickable(true);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout pickRow(String label, View.OnClickListener l) {
        LinearLayout r = Ui.hbox(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(Ui.ripple(Ui.card(act, Theme.SURF2, 14, Theme.STROKE), 0x22FFFFFF));
        r.setPadding(Ui.px(act, 12), Ui.px(act, 12), Ui.px(act, 12), Ui.px(act, 12));
        r.setClickable(true);
        r.setOnClickListener(l);
        TextView t = Ui.text(act, label, 13f, Theme.TEXT2, Ui.medium(act));
        t.setLayoutParams(Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        r.addView(Ui.icon(act, R.drawable.ic_chevron, Theme.MUTED, 15f));
        return r;
    }

    private void chooseEngine() {
        java.util.List<Engines.E> list = Engines.all();
        String[] names = new String[list.size()];
        String[] subs = new String[list.size()];
        int sel = 0;
        for (int i = 0; i < list.size(); i++) {
            names[i] = (i + 1) + ". " + list.get(i).label;
            subs[i] = list.get(i).hint;
            if (list.get(i).id.equals(s.engine())) sel = i;
        }
        Dlg.choose(act, "وكيل GitHub Actions", names, subs, sel, new Dlg.OnPick() {
            public void onPick(int i) {
                Engines.E e = Engines.all().get(i);
                s.setEngine(e.id);
                if (!e.models.isEmpty()) s.setEngineModel(e.models.get(0).id);
                engineLabel.setText(e.label);
                modelLabel.setText(Engines.labelOf(s.engine(), s.engineModel()));
            }
        });
    }

    private void chooseModel() {
        final java.util.List<Providers.M> ms = Engines.get(s.engine()).models;
        if (ms.isEmpty()) {
            Dlg.input(act, "اسم الموديل", "model-id", s.engineModel(), false, new Dlg.OnText() {
                public void onText(String value) {
                    s.setEngineModel(value);
                    modelLabel.setText(value);
                }
            });
            return;
        }
        String[] names = new String[ms.size()];
        String[] subs = new String[ms.size()];
        int sel = 0;
        for (int i = 0; i < ms.size(); i++) {
            names[i] = ms.get(i).name;
            subs[i] = ms.get(i).note;
            if (ms.get(i).id.equals(s.engineModel())) sel = i;
        }
        Dlg.choose(act, "موديل " + Engines.get(s.engine()).label, names, subs, sel, new Dlg.OnPick() {
            public void onPick(int i) {
                s.setEngineModel(ms.get(i).id);
                modelLabel.setText(ms.get(i).name);
            }
        });
    }

    private void start() {
        final String token = tokenField.getText().toString().trim();
        if (token.isEmpty()) {
            Toast.makeText(act, "لازم توكن GitHub عشان ندير يشتغل", Toast.LENGTH_SHORT).show();
            return;
        }
        s.setToken(token);
        if (s.engineModel() == null || s.engineModel().isEmpty()) {
            Toast.makeText(act, "اختار موديل للوكيل", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(act, "بنتحقق من التوكن…", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            public void run() {
                String login = "";
                String err = null;
                try {
                    JSONObject u = new GitHub(s).me();
                    login = u.optString("login");
                } catch (Throwable t) {
                    err = GitHub.errText(t);
                }
                final String l = login;
                final String e = err;
                ui.post(new Runnable() {
                    public void run() {
                        if (e != null) {
                            Toast.makeText(act, "التوكن مش شغال: " + e, Toast.LENGTH_LONG).show();
                            return;
                        }
                        s.setLogin(l);
                        main.showMain();
                    }
                });
            }
        }).start();
    }
}
