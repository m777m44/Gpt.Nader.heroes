package com.nadir.agent;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** مساحة العمل: الريبوهات، تصفّح الملفات، تشغيلات Actions وتنزيل الـartifacts */
final class WorkspaceScreen {
    private static final int MODE_REPOS = 0;
    private static final int MODE_RUNS = 1;

    final View root;

    private final Activity act;
    private final Store s;
    private final GitHub gh;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private LinearLayout content;
    private ScrollView scroll;
    private TextView title;
    private LinearLayout tabRepos, tabRuns;
    private int mode = MODE_REPOS;
    private String repoPath = null;   // مسار تصفّح داخل الريبو، null = قائمة الريبوهات

    WorkspaceScreen(Activity a, Store store, GitHub github) {
        this.act = a;
        this.s = store;
        this.gh = github;

        LinearLayout col = Ui.vbox(a);
        col.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout head = Ui.hbox(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.px(a, 18), Ui.px(a, 14), Ui.px(a, 14), Ui.px(a, 8));

        title = Ui.text(a, "مساحة العمل", 20f, Theme.TEXT, Ui.bold(a));
        title.setLayoutParams(Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);

        ImageView ic = Ui.icon(a, R.drawable.ic_refresh, Theme.TEXT2, 20f);
        LinearLayout refresh = new LinearLayout(a);
        refresh.setGravity(Gravity.CENTER);
        refresh.setBackground(Ui.ripple(Ui.card(a, Theme.SURF, 14, Theme.STROKE), 0x33FFFFFF));
        refresh.setLayoutParams(Ui.lp(Ui.px(a, 40), Ui.px(a, 40)));
        refresh.addView(ic);
        refresh.setClickable(true);
        refresh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { reload(); }
        });
        head.addView(refresh);
        col.addView(head);

        LinearLayout seg = Ui.hbox(a);
        seg.setPadding(Ui.px(a, 16), 0, Ui.px(a, 16), Ui.px(a, 8));
        tabRepos = segButton("الريبوهات");
        tabRuns = segButton("التشغيلات");
        LinearLayout.LayoutParams p1 = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p1.leftMargin = Ui.px(a, 4);
        tabRepos.setLayoutParams(p1);
        LinearLayout.LayoutParams p2 = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p2.leftMargin = Ui.px(a, 8);
        tabRuns.setLayoutParams(p2);
        tabRepos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setMode(MODE_REPOS); }
        });
        tabRuns.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { setMode(MODE_RUNS); }
        });
        seg.addView(tabRepos);
        seg.addView(tabRuns);
        col.addView(seg);

        scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        content = Ui.vbox(a);
        content.setPadding(Ui.px(a, 16), Ui.px(a, 6), Ui.px(a, 16), Ui.px(a, 20));
        scroll.addView(content);
        col.addView(scroll, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root = col;
        paintTabs();
        loadRepos();
    }

    private LinearLayout segButton(String label) {
        LinearLayout b = new LinearLayout(act);
        b.setGravity(Gravity.CENTER);
        b.setPadding(0, Ui.px(act, 10), 0, Ui.px(act, 10));
        TextView t = Ui.text(act, label, 13f, Theme.TEXT2, Ui.bold(act));
        t.setTag(label);
        b.addView(t);
        b.setClickable(true);
        return b;
    }

    private void paintTabs() {
        style(tabRepos, mode == MODE_REPOS);
        style(tabRuns, mode == MODE_RUNS);
    }

    private void style(LinearLayout b, boolean on) {
        b.setBackground(on
                ? Ui.grad(act, Theme.accent, Theme.accent2(), 14)
                : Ui.card(act, Theme.SURF, 14, Theme.STROKE));
        TextView t = (TextView) b.getChildAt(0);
        t.setTextColor(on ? 0xFFFFFFFF : Theme.TEXT2);
    }

    private void setMode(int m) {
        mode = m;
        paintTabs();
        repoPath = null;
        if (m == MODE_REPOS) loadRepos();
        else loadRuns();
    }

    void reload() {
        if (mode == MODE_REPOS) {
            if (repoPath != null) loadFiles(repoPath);
            else loadRepos();
        } else {
            loadRuns();
        }
    }

    void onShown() {
        if (content.getChildCount() == 0) reload();
    }

    // ---------------- أدوات مساعدة ----------------

    private void clear() {
        content.removeAllViews();
    }

    private void loading(String text) {
        clear();
        LinearLayout box = Ui.vbox(act);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, Ui.px(act, 40), 0, 0);
        TextView t = Ui.text(act, text, 14f, Theme.MUTED, Ui.medium(act));
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        content.addView(box);
    }

    private void error(String text) {
        clear();
        LinearLayout card = Ui.vbox(act);
        card.setBackground(Ui.card(act, 0x1FFF5C7A, 16, 0x55FF5C7A));
        card.setPadding(Ui.px(act, 14), Ui.px(act, 12), Ui.px(act, 14), Ui.px(act, 12));
        card.addView(Ui.text(act, "تعذّر التحميل", 13f, Theme.ERR, Ui.bold(act)));
        card.addView(Ui.spacer(act, 4));
        card.addView(Ui.text(act, text, 13f, Theme.TEXT2, Ui.regular(act)));
        content.addView(card);
        content.addView(Ui.spacer(act, 10));
        content.addView(primaryButton("إعادة المحاولة", new View.OnClickListener() {
            public void onClick(View v) { reload(); }
        }));
    }

    private LinearLayout primaryButton(String label, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(act);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.ripple(Ui.grad(act, Theme.accent, Theme.accent2(), 14), 0x44FFFFFF));
        b.setPadding(Ui.px(act, 14), Ui.px(act, 12), Ui.px(act, 14), Ui.px(act, 12));
        b.addView(Ui.text(act, label, 14f, 0xFFFFFFFF, Ui.bold(act)));
        b.setClickable(true);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout rowCard(String main, String sub, String badge, View.OnClickListener l) {
        LinearLayout r = Ui.hbox(act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(Ui.ripple(Ui.card(act, Theme.SURF, 16, Theme.STROKE), 0x22FFFFFF));
        r.setPadding(Ui.px(act, 14), Ui.px(act, 12), Ui.px(act, 14), Ui.px(act, 12));
        LinearLayout.LayoutParams rp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.bottomMargin = Ui.px(act, 8);
        r.setLayoutParams(rp);
        r.setClickable(true);
        r.setOnClickListener(l);

        ImageView ic = Ui.icon(act, R.drawable.ic_repo, Theme.accent, 18f);
        r.addView(ic);

        LinearLayout col = Ui.vbox(act);
        LinearLayout.LayoutParams cp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Ui.px(act, 10);
        cp.rightMargin = Ui.px(act, 8);
        col.setLayoutParams(cp);
        col.addView(Ui.text(act, main, 14f, Theme.TEXT, Ui.medium(act)));
        if (sub != null && !sub.isEmpty()) col.addView(Ui.text(act, sub, 11f, Theme.MUTED, Ui.regular(act)));
        r.addView(col);

        if (badge != null && !badge.isEmpty()) {
            TextView b = Ui.text(act, badge, 10f, Theme.accent, Ui.bold(act));
            b.setBackground(Ui.card(act, Theme.withAlpha(Theme.accent, 0.16f), 8, Theme.withAlpha(Theme.accent, 0.4f)));
            b.setPadding(Ui.px(act, 7), Ui.px(act, 3), Ui.px(act, 7), Ui.px(act, 3));
            r.addView(b);
        }
        return r;
    }

    // ---------------- الريبوهات ----------------

    private void loadRepos() {
        loading("بجيب ريبوهاتك…");
        final String token = s.token();
        if (token == null || token.isEmpty()) {
            clear();
            content.addView(Ui.text(act, "محتاج توكن GitHub الأول — افتح الإعدادات ← الحساب.", 14f,
                    Theme.TEXT2, Ui.regular(act)));
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONArray arr = gh.repos(30);
                    ui.post(new Runnable() {
                        public void run() { showRepos(arr); }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() { error(GitHub.errText(t)); }
                    });
                }
            }
        }).start();
    }

    private void showRepos(JSONArray arr) {
        clear();
        if (arr.length() == 0) {
            content.addView(Ui.text(act, "مفيش ريبوهات على الحساب. اطلب من ندير ينشئ واحد.", 14f,
                    Theme.TEXT2, Ui.regular(act)));
            return;
        }
        content.addView(Ui.text(act, arr.length() + " ريبو · اضغط للتصفّح", 12f, Theme.MUTED, Ui.medium(act)));
        content.addView(Ui.spacer(act, 8));
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject r = arr.optJSONObject(i);
            if (r == null) continue;
            final String full = r.optString("full_name");
            String sub = r.optString("description", "");
            if (sub.isEmpty()) sub = "آخر تحديث " + GitHub.head(r.optString("updated_at", ""), 10);
            content.addView(rowCard(full, sub, r.optBoolean("private") ? "خاص" : "عام",
                    new View.OnClickListener() {
                        public void onClick(View v) { openRepo(full); }
                    }));
        }
    }

    private void openRepo(String full) {
        s.setRepo(full);
        repoPath = "";
        loadFiles("");
    }

    private void loadFiles(final String path) {
        final String repo = s.repo();
        if (repo == null || repo.isEmpty()) {
            loadRepos();
            return;
        }
        loading("بفتح " + repo + "…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONArray arr = gh.contents(repo, path, "");
                    ui.post(new Runnable() {
                        public void run() { showFiles(repo, path, arr); }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() { error(GitHub.errText(t)); }
                    });
                }
            }
        }).start();
    }

    private void showFiles(final String repo, final String path, JSONArray arr) {
        clear();
        LinearLayout crumb = Ui.hbox(act);
        crumb.setGravity(Gravity.CENTER_VERTICAL);
        ImageView back = Ui.icon(act, R.drawable.ic_back, Theme.TEXT2, 18f);
        LinearLayout backBtn = new LinearLayout(act);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setBackground(Ui.ripple(Ui.card(act, Theme.SURF, 12, Theme.STROKE), 0x33FFFFFF));
        backBtn.setLayoutParams(Ui.lp(Ui.px(act, 34), Ui.px(act, 34)));
        backBtn.addView(back);
        backBtn.setClickable(true);
        backBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (path.isEmpty()) {
                    repoPath = null;
                    loadRepos();
                } else {
                    String up = path.contains("/") ? path.substring(0, path.lastIndexOf('/')) : "";
                    repoPath = up;
                    loadFiles(up);
                }
            }
        });
        crumb.addView(backBtn);

        TextView t = Ui.text(act, repo + (path.isEmpty() ? "" : " / " + path), 13f, Theme.TEXT, Ui.medium(act));
        LinearLayout.LayoutParams tp = Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = Ui.px(act, 10);
        t.setLayoutParams(tp);
        crumb.addView(t);
        content.addView(crumb);
        content.addView(Ui.spacer(act, 10));

        if (arr.length() == 0) {
            content.addView(Ui.text(act, "المجلد فاضي", 13f, Theme.MUTED, Ui.regular(act)));
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String name = o.optString("name");
            final String type = o.optString("type");
            final String childPath = o.optString("path");
            String sub = "dir".equals(type) ? "مجلد" : (o.optInt("size") / 1024) + " KB";
            LinearLayout r = rowCard(name, sub, "dir".equals(type) ? "" : "ملف", new View.OnClickListener() {
                public void onClick(View v) {
                    if ("dir".equals(type)) {
                        repoPath = childPath;
                        loadFiles(childPath);
                    } else {
                        openFile(repo, childPath);
                    }
                }
            });
            if ("dir".equals(type)) {
                ImageView ic = (ImageView) r.getChildAt(0);
                ic.setImageResource(R.drawable.ic_folder);
            }
            content.addView(r);
        }
    }

    private void openFile(final String repo, final String path) {
        loading("بقرأ " + path + "…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    final String txt = gh.readText(repo, path, "");
                    ui.post(new Runnable() {
                        public void run() { showFileDialog(path, txt); }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() { error(GitHub.errText(t)); }
                    });
                }
            }
        }).start();
    }

    private void showFileDialog(String path, String txt) {
        reload();
        LinearLayout c = Ui.vbox(act);
        c.addView(Ui.text(act, path, 15f, Theme.TEXT, Ui.bold(act)));
        c.addView(Ui.spacer(act, 8));
        String body = txt.length() > 6000 ? txt.substring(0, 6000) + "\n…" : txt;
        TextView t = Ui.text(act, body, 11f, 0xFF9FE8D8, Ui.mono());
        t.setBackground(Ui.round(act, 0xFF0B0E18, 12));
        t.setPadding(Ui.px(act, 10), Ui.px(act, 10), Ui.px(act, 10), Ui.px(act, 10));
        ScrollView sv = new ScrollView(act);
        sv.addView(t);
        sv.setLayoutParams(Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.px(act, 380)));
        c.addView(sv);
        Dlg.custom(act, c);
    }

    // ---------------- التشغيلات ----------------

    private void loadRuns() {
        final String repo = s.repo();
        clear();
        if (repo == null || repo.isEmpty()) {
            content.addView(Ui.text(act, "اختار ريبو الأول من تبويب «الريبوهات» عشان تشوف تشغيلاته.",
                    14f, Theme.TEXT2, Ui.regular(act)));
            return;
        }
        loading("بجيب تشغيلات " + repo + "…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONArray arr = gh.runs(repo, 15);
                    ui.post(new Runnable() {
                        public void run() { showRuns(repo, arr); }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() { error(GitHub.errText(t)); }
                    });
                }
            }
        }).start();
    }

    private void showRuns(final String repo, JSONArray arr) {
        clear();
        content.addView(Ui.text(act, repo, 12f, Theme.MUTED, Ui.medium(act)));
        content.addView(Ui.spacer(act, 8));
        if (arr.length() == 0) {
            content.addView(Ui.text(act, "مفيش تشغيلات لسه.", 13f, Theme.TEXT2, Ui.regular(act)));
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final JSONObject r = arr.optJSONObject(i);
            if (r == null) continue;
            final long id = r.optLong("id");
            String st = r.optString("status");
            String cc = r.optString("conclusion", "");
            String badge = cc.isEmpty() ? st : cc;
            String sub = r.optString("name") + " · " + GitHub.head(r.optString("created_at", ""), 10);
            content.addView(rowCard("#" + id, sub, badge, new View.OnClickListener() {
                public void onClick(View v) { openRun(repo, id); }
            }));
        }
    }

    private void openRun(final String repo, final long id) {
        loading("بفتح التشغيل #" + id + "…");
        new Thread(new Runnable() {
            public void run() {
                try {
                    final JSONObject run = gh.run(repo, id);
                    final JSONArray jobs = gh.jobs(repo, id);
                    final JSONArray arts = gh.artifacts(repo, id);
                    ui.post(new Runnable() {
                        public void run() { showRunDialog(repo, id, run, jobs, arts); }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() { error(GitHub.errText(t)); }
                    });
                }
            }
        }).start();
    }

    private void showRunDialog(final String repo, final long id, JSONObject run, JSONArray jobs, JSONArray arts) {
        reload();
        LinearLayout c = Ui.vbox(act);
        c.addView(Ui.text(act, "#" + id + " " + run.optString("name"), 15f, Theme.TEXT, Ui.bold(act)));
        c.addView(Ui.text(act, run.optString("status") + (run.optString("conclusion").isEmpty()
                ? "" : " · " + run.optString("conclusion")) + " · " + run.optString("head_branch"),
                12f, Theme.MUTED, Ui.regular(act)));
        c.addView(Ui.spacer(act, 10));

        for (int i = 0; i < jobs.length(); i++) {
            JSONObject j = jobs.optJSONObject(i);
            if (j == null) continue;
            String cc = j.optString("conclusion", "?");
            c.addView(Ui.text(act, (("success".equals(cc) ? "✓ " : "failure".equals(cc) ? "✗ " : "• "))
                    + j.optString("name") + " — " + cc, 12f,
                    "success".equals(cc) ? Theme.OK : "failure".equals(cc) ? Theme.ERR : Theme.TEXT2,
                    Ui.medium(act)));
        }
        c.addView(Ui.spacer(act, 12));
        c.addView(Ui.text(act, "الملفات الناتجة", 13f, Theme.TEXT, Ui.bold(act)));
        c.addView(Ui.spacer(act, 6));

        if (arts.length() == 0) {
            c.addView(Ui.text(act, "مفيش artifacts في التشغيل ده.", 12f, Theme.MUTED, Ui.regular(act)));
        }
        for (int i = 0; i < arts.length(); i++) {
            final JSONObject o = arts.optJSONObject(i);
            if (o == null) continue;
            final long aid = o.optLong("id");
            final String name = o.optString("name");
            LinearLayout r = Ui.hbox(act);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(Ui.ripple(Ui.card(act, Theme.SURF2, 14, Theme.STROKE), 0x33FFFFFF));
            r.setPadding(Ui.px(act, 12), Ui.px(act, 11), Ui.px(act, 12), Ui.px(act, 11));
            LinearLayout.LayoutParams rp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = Ui.px(act, 6);
            r.setLayoutParams(rp);
            r.setClickable(true);
            TextView t = Ui.text(act, name + "  ·  " + (o.optLong("size_in_bytes") / 1024) + " KB", 13f,
                    Theme.TEXT2, Ui.medium(act));
            t.setLayoutParams(Ui.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            r.addView(t);
            r.addView(Ui.icon(act, R.drawable.ic_download, Theme.accent, 17f));
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { download(repo, aid, name); }
            });
            c.addView(r);
        }
        Dlg.custom(act, c);
    }

    private void download(final String repo, final long artifactId, final String name) {
        Toast.makeText(act, "بنزّل " + name + "…", Toast.LENGTH_SHORT).show();
        final File filesDir = act.getApplicationContext().getFilesDir();
        new Thread(new Runnable() {
            public void run() {
                try {
                    final String path = gh.downloadArtifact(filesDir, repo, artifactId, name);
                    ui.post(new Runnable() {
                        public void run() {
                            if (path.startsWith("تم التنزيل")) {
                                Toast.makeText(act, path, Toast.LENGTH_LONG).show();
                                return;
                            }
                            final String p = path;
                            Dlg.confirm(act, "الملف جاهز", "تم استخراج:\n" + new File(p).getName()
                                    + "\n\nتحب تثبته الآن؟", new Runnable() {
                                public void run() { MainActivity.install(act, new File(p)); }
                            });
                        }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        public void run() {
                            Toast.makeText(act, GitHub.errText(t), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }
}
