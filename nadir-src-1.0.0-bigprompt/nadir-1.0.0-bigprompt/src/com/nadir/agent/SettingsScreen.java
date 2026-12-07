package com.nadir.agent;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** الإعدادات: الحساب، الموديل، المساعد، المظهر، البيانات */
final class SettingsScreen {
    final View root;

    private final Activity act;
    private final Store s;
    private final MainActivity main;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout content;

    SettingsScreen(Activity a, Store store, MainActivity m) {
        this.act = a;
        this.s = store;
        this.main = m;

        LinearLayout col = Ui.vbox(a);
        col.setLayoutParams(new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout head = Ui.hbox(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.px(a, 18), Ui.px(a, 14), Ui.px(a, 18), Ui.px(a, 6));
        TextView t = Ui.text(a, "الإعدادات", 20f, Theme.TEXT, Ui.bold(a));
        t.setLayoutParams(Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(t);
        col.addView(head);

        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        content = Ui.vbox(a);
        content.setPadding(Ui.px(a, 16), Ui.px(a, 4), Ui.px(a, 16), Ui.px(a, 26));
        sv.addView(content);
        col.addView(sv, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root = col;
        rebuild();
    }

    void rebuild() {
        content.removeAllViews();

        section("الحساب");
        content.addView(row("توكن GitHub", s.login().isEmpty() ? "غير متصل — اضغط للربط"
                        : "@" + s.login() + " · متصل", new View.OnClickListener() {
            public void onClick(View v) { tokenDialog(); }
        }));
        content.addView(row("فتح صفحة إنشاء توكن", "صلاحيات repo + workflow", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(
                            "https://github.com/settings/tokens/new?scopes=repo,workflow"
                                    + "&description=Nadir%20Native")));
                } catch (Throwable t) {
                    Toast.makeText(act, "مفيش متصفح", Toast.LENGTH_SHORT).show();
                }
            }
        }));

        section("مزوّد الموديل (اختياري — بيمنع «المزوّد زحمان»)");
        content.addView(row("مفتاح Kilo المجاني",
                s.hasApiKey() ? "✅ متفعّل — مفيش حد على الـIP"
                              : "⚠ مش متفعّل · اضغط (دقيقتين وبدون كارت)",
                new View.OnClickListener() {
            public void onClick(View v) { apiKeyDialog(); }
        }));
        content.addView(row("افتح صفحة المفتاح", "kilo.ai · التسجيل مجاني", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    act.startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://app.kilo.ai/settings/api-keys")));
                } catch (Throwable t) {
                    Toast.makeText(act, "مفيش متصفح", Toast.LENGTH_SHORT).show();
                }
            }
        }));

        section("الوكيل (GitHub Actions)");
        content.addView(row("الوكيل", Engines.get(s.engine()).label + " · "
                + Engines.get(s.engine()).hint, new View.OnClickListener() {
            public void onClick(View v) { pickEngine(); }
        }));
        content.addView(row("موديل الوكيل", engineModelLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickEngineModel(); }
        }));
        content.addView(row("وضع الوكيل", "plan".equals(s.mode()) ? "قراءة/تخطيط" : "تنفيذ", new View.OnClickListener() {
            public void onClick(View v) { pickEngineMode(); }
        }));
        content.addView(row("ريبو الباص", (s.login().isEmpty() ? "" : s.login() + "/") + Bus.NAME
                + " · يُنشأ تلقائيًا", new View.OnClickListener() {
            public void onClick(View v) {
                String login = s.login();
                if (login.isEmpty()) {
                    toast("اربط GitHub الأول");
                    return;
                }
                try {
                    act.startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/" + login + "/" + Bus.NAME)));
                } catch (Throwable t) {
                    toast("مفيش متصفح");
                }
            }
        }));

        section("التشغيل في الخلفية");
        content.addView(row("منع إيقاف المهمة", batteryLabel(), new View.OnClickListener() {
            public void onClick(View v) { askBattery(); }
        }));

        section("المساعد");
        content.addView(row("تعليمات النظام", "تخصيص أسلوب ندير وقواعد عمله", new View.OnClickListener() {
            public void onClick(View v) {
                Dlg.input(act, "تعليمات النظام", "اكتب التعليمات…", s.systemPrompt(), true, new Dlg.OnText() {
                    public void onText(String value) {
                        s.setSystemPrompt(value.trim().isEmpty() ? Store.MAHMOUD_SYS : value);
                        toast("تم الحفظ");
                    }
                });
            }
        }));
        content.addView(row("درجة الإبداع", tempLabel(), new View.OnClickListener() {
            public void onClick(View v) { pickTemp(); }
        }));

        section("المظهر");
        content.addView(accentPicker());

        section("البيانات");
        content.addView(row("مسح المحادثة", "يمسح السجل من الجهاز", new View.OnClickListener() {
            public void onClick(View v) {
                Dlg.confirm(act, "مسح المحادثة؟", "هيتشال كل سجل المحادثة من الجهاز.", new Runnable() {
                    public void run() {
                        main.clearChat();
                        toast("تم المسح");
                    }
                });
            }
        }));
        content.addView(row("حذف التوكن", "تسجيل خروج من GitHub", new View.OnClickListener() {
            public void onClick(View v) {
                Dlg.confirm(act, "حذف التوكن؟", "التطبيق هيفقد الوصول لحسابك لحد ما تربطه تاني.",
                        new Runnable() {
                            public void run() {
                                s.setToken("");
                                s.setLogin("");
                                rebuild();
                                toast("تم الحذف");
                            }
                        });
            }
        }));

        section("برومت الوكيل");
        content.addView(row("برومت محمود — الهوية الكاملة",
                "183 سطر · الـ11 قانون · عدّل أو رجّع للافتراضي",
                new View.OnClickListener() {
            public void onClick(View v) { devPromptDialog(); }
        }));

        section("المطوّر والحقوق");
        content.addView(creditCard());

        section("عن التطبيق");
        content.addView(aboutCard());
    }

    // ---------------- عناصر ----------------

    private void section(String title) {
        TextView t = Ui.text(act, title, 12f, Theme.accent, Ui.bold(act));
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.px(act, 16);
        lp.bottomMargin = Ui.px(act, 8);
        t.setLayoutParams(lp);
        content.addView(t);
    }

    private LinearLayout row(String title, String sub, View.OnClickListener l) {
        LinearLayout r = Ui.hbox(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(Ui.ripple(Ui.card(act, Theme.SURF, 16, Theme.STROKE), 0x22FFFFFF));
        r.setPadding(Ui.px(act, 14), Ui.px(act, 12), Ui.px(act, 12), Ui.px(act, 12));
        LinearLayout.LayoutParams rp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.bottomMargin = Ui.px(act, 8);
        r.setLayoutParams(rp);
        r.setClickable(true);
        r.setOnClickListener(l);

        LinearLayout col = Ui.vbox(act);
        col.setLayoutParams(Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(Ui.text(act, title, 14f, Theme.TEXT, Ui.medium(act)));
        if (sub != null && !sub.isEmpty()) {
            TextView st = Ui.text(act, sub, 11f, Theme.MUTED, Ui.regular(act));
            st.setMaxLines(2);
            col.addView(st);
        }
        r.addView(col);
        r.addView(Ui.icon(act, R.drawable.ic_chevron, Theme.MUTED, 15f));
        return r;
    }

    private View accentPicker() {
        LinearLayout box = Ui.hbox(act);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(Ui.card(act, Theme.SURF, 16, Theme.STROKE));
        box.setPadding(Ui.px(act, 14), Ui.px(act, 14), Ui.px(act, 14), Ui.px(act, 14));
        for (int i = 0; i < Theme.ACCENTS.length; i++) {
            final int color = Theme.ACCENTS[i];
            View dot = new View(act);
            LinearLayout.LayoutParams dp = Ui.lp(Ui.px(act, 38), Ui.px(act, 38));
            dp.leftMargin = Ui.px(act, 5);
            dp.rightMargin = Ui.px(act, 5);
            dot.setLayoutParams(dp);
            boolean on = s.accent() == color;
            dot.setBackground(on
                    ? Ui.card(act, color, 19, 0xFFFFFFFF)
                    : Ui.round(act, color, 19));
            dot.setClickable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    s.setAccent(color);
                    Theme.accent = color;
                    main.rebuildAll();
                }
            });
            box.addView(dot);
        }
        return box;
    }


    /** كارت الحقوق الكامل — المطور + القنوات + زر الشاشة الكاملة */
    private View creditCard() {
        LinearLayout c = Credit.card(act, new Runnable() {
            public void run() { Credit.full(act); }
        });
        return c;
    }

    /** برومت المطور — هوية «ندير» الكاملة (11 قانون) */
    private void devPromptDialog() {
        final android.widget.EditText in = new android.widget.EditText(act);
        in.setText(s.systemPrompt());
        in.setTextSize(10.5f);
        in.setGravity(Gravity.TOP | Gravity.START);
        in.setPadding(Ui.px(act, 10), Ui.px(act, 10), Ui.px(act, 10), Ui.px(act, 10));
        in.setMinLines(14);
        in.setBackground(Ui.card(act, 0xFF0C0F1A, 12, Theme.STROKE));
        in.setTextColor(Theme.TEXT2);

        android.widget.ScrollView sc = new android.widget.ScrollView(act);
        sc.addView(in);

        new android.app.AlertDialog.Builder(act)
                .setTitle("برومت ندير")
                .setMessage("ده اللي بيوجّه الوكيل. عدّله زي ما تحب، أو رجّعه للافتراضي.")
                .setView(sc)
                .setPositiveButton("حفظ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        s.setSystemPrompt(in.getText().toString());
                        toast("✅ البرومت اتحفظ");
                        rebuild();
                    }
                })
                .setNeutralButton("الافتراضي", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        s.setSystemPrompt(Store.MAHMOUD_SYS);
                        toast("✅ رجع للافتراضي");
                        rebuild();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private View aboutCard() {
        LinearLayout c = Ui.vbox(act);
        c.setBackground(Ui.card(act, Theme.SURF, 18, Theme.STROKE));
        c.setPadding(Ui.px(act, 16), Ui.px(act, 16), Ui.px(act, 16), Ui.px(act, 16));

        LinearLayout top = Ui.hbox(act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout mark = new LinearLayout(act);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.grad(act, Theme.accent, Theme.accent2(), 14));
        mark.setLayoutParams(Ui.lp(Ui.px(act, 44), Ui.px(act, 44)));
        mark.addView(Ui.text(act, "م", 22f, 0xFFFFFFFF, Ui.xbold(act)));
        top.addView(mark);
        LinearLayout titles = Ui.vbox(act);
        LinearLayout.LayoutParams tp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = Ui.px(act, 12);
        titles.setLayoutParams(tp);
        titles.addView(Ui.text(act, "ندير — نسخة أصلية", 15f, Theme.TEXT, Ui.bold(act)));
        titles.addView(Ui.text(act, AppInfo.version(act) + " · بدون WebView أو HTML/JS", 11f, Theme.MUTED, Ui.regular(act)));
        top.addView(titles);
        c.addView(top);

        c.addView(Ui.spacer(act, 12));
        c.addView(Ui.text(act, "واجهة أندرويد أصلية 100% (Java + Views). الوكيل الذكي، أدوات GitHub، "
                + "والتصميم كلهم جوه التطبيق — مفيش صفحة ويب مخفية.", 12f, Theme.TEXT2, Ui.regular(act)));
        c.addView(Ui.spacer(act, 10));
        c.addView(Ui.spacer(act, 8));
        final TextView creditLink = Ui.text(act, "الحقوق الكاملة والقنوات ←", 11.5f, Theme.accent, Ui.medium(act));
        creditLink.setClickable(true);
        creditLink.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Credit.full(act); }
        });
        c.addView(creditLink);
        return c;
    }

    // ---------------- الحوارات ----------------


    /** حوار إدخال مفتاح Kilo — بيشيل حد الـIP المجاني */
    private void apiKeyDialog() {
        final android.widget.EditText in = new android.widget.EditText(act);
        in.setHint("kil_... أو المفتاح من app.kilo.ai");
        in.setText(s.apiKey());
        in.setTextSize(13f);
        in.setPadding(30, 24, 30, 24);
        new android.app.AlertDialog.Builder(act)
                .setTitle("مفتاح Kilo المجاني")
                .setMessage("بياخد دقيقتين من غير كارت. المفتاح بيخلي التطبيق يستخدم 500 موديل "
                        + "من غير حد الـIP المجاني. سيب الحقل فاضي للمزوّد بدون مفتاح.")
                .setView(in)
                .setPositiveButton("حفظ", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        s.setApiKey(in.getText().toString());
                        toast(s.hasApiKey() ? "✅ المفتاح اتحفظ" : "اتشال");
                        rebuild();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void tokenDialog() {
        Dlg.input(act, "توكن GitHub", "ghp_… أو github_pat_…", s.token(), false, new Dlg.OnText() {
            public void onText(String value) {
                s.setToken(value);
                verifyToken();
            }
        });
    }

    private void verifyToken() {
        final String token = s.token();
        if (token.isEmpty()) {
            rebuild();
            return;
        }
        toast("بنتحقق من التوكن…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    JSONObject u = new GitHub(s).me();
                    s.setLogin(u.optString("login"));
                    ui.post(new Runnable() {
                        public void run() {
                            toast("تم الربط ✓");
                            rebuild();
                        }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() {
                            toast("التوكن مش شغال: " + GitHub.errText(t));
                            rebuild();
                        }
                    });
                }
            }
        }).start();
    }

    private String engineModelLabel() {
        String m = s.engineModel();
        if (m == null || m.isEmpty()) return "اختار موديل";
        String name = Engines.labelOf(s.engine(), m);
        return name.equals(m) ? m : name + " · " + m;
    }

    private void pickEngine() {
        final List<Engines.E> list = Engines.all();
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
                Engines.E e = list.get(i);
                s.setEngine(e.id);
                if (!e.models.isEmpty()) s.setEngineModel(e.models.get(0).id);
                else s.setEngineModel("");
                rebuild();
                main.refreshEngines();
                toast("الوكيل: " + e.label);
            }
        });
    }

    private void pickEngineModel() {
        final List<Providers.M> ms = Engines.get(s.engine()).models;
        if (ms.isEmpty()) {
            Dlg.input(act, "موديل الوكيل", "model-id", s.engineModel(), false, new Dlg.OnText() {
                public void onText(String value) {
                    s.setEngineModel(value);
                    rebuild();
                    main.refreshEngines();
                }
            });
            return;
        }
        String[] names = new String[ms.size()];
        String[] subs = new String[ms.size()];
        int sel = 0;
        for (int i = 0; i < ms.size(); i++) {
            names[i] = ms.get(i).name;
            subs[i] = ms.get(i).note + " · " + ms.get(i).id;
            if (ms.get(i).id.equals(s.engineModel())) sel = i;
        }
        Dlg.choose(act, "موديل " + Engines.get(s.engine()).label, names, subs, sel, new Dlg.OnPick() {
            public void onPick(int i) {
                s.setEngineModel(ms.get(i).id);
                rebuild();
                main.refreshEngines();
            }
        });
    }

    private void pickEngineMode() {
        String[] names = {"تنفيذ", "قراءة/تخطيط"};
        String[] subs = {"الوكيل يعدّل الملفات ويعمل commit", "الوكيل يقرأ ويخطط بس (للأدوات اللي بتدعمه)"};
        int sel = "plan".equals(s.mode()) ? 1 : 0;
        Dlg.choose(act, "وضع الوكيل", names, subs, sel, new Dlg.OnPick() {
            public void onPick(int i) {
                s.setMode(i == 1 ? "plan" : "build");
                rebuild();
                main.refreshEngines();
            }
        });
    }

    private String tempLabel() {
        float t = s.temp();
        if (t <= 0.15f) return "دقيق · " + t;
        if (t <= 0.45f) return "متوازن · " + t;
        return "إبداعي · " + t;
    }

    private void pickTemp() {
        final float[] vals = {0f, 0.3f, 0.7f};
        String[] names = {"دقيق (0.0)", "متوازن (0.3)", "إبداعي (0.7)"};
        String[] subs = {"أفضل للكود والأدوات", "الافتراضي", "أفكار وكتابة حرة"};
        int sel = 1;
        for (int i = 0; i < vals.length; i++) if (Math.abs(vals[i] - s.temp()) < 0.01f) sel = i;
        Dlg.choose(act, "درجة الإبداع", names, subs, sel, new Dlg.OnPick() {
            public void onPick(int i) {
                s.setTemp(vals[i]);
                rebuild();
            }
        });
    }

    private boolean batteryFree() {
        try {
            android.os.PowerManager pm =
                    (android.os.PowerManager) act.getSystemService(android.content.Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(act.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    private String batteryLabel() {
        return batteryFree() ? "مسموح — النظام مش هيوقف ندير في الخلفية"
                             : "مش مسموح — اضغط واسمح عشان المهمة تكمّل";
    }

    private void askBattery() {
        if (batteryFree()) {
            toast("مسموح بالفعل");
            return;
        }
        try {
            act.startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + act.getPackageName())));
        } catch (Throwable t) {
            try {
                act.startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Throwable t2) {
                toast("افتح إعدادات البطارية واسمح لندير");
            }
        }
    }

    private void toast(String t) {
        Toast.makeText(act, t, Toast.LENGTH_SHORT).show();
    }
}
