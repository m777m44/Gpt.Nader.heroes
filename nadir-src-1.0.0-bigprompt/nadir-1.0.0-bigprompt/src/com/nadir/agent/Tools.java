package com.nadir.agent;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/** تعريف الأدوات للموديل + تنفيذها على GitHub */
final class Tools {
    private final GitHub gh;
    private final Store s;
    private final File filesDir;

    private final android.content.res.AssetManager assets;

    Tools(Context c, Store s) {
        this.s = s;
        this.gh = new GitHub(s);
        this.filesDir = c.getApplicationContext().getFilesDir();
        this.assets = c.getApplicationContext().getAssets();
    }

    GitHub github() { return gh; }

    // ---------- مخططات الأدوات ----------

    private static JSONObject prop(String type, String desc) throws Exception {
        JSONObject o = new JSONObject();
        o.put("type", type);
        o.put("description", desc);
        return o;
    }

    /** الشكل اللي OpenAI والمزوّدين المتوافقين معاه بيقبلوه: {"type":"function","function":{…}} */
    private static JSONObject fn(String name, String desc, JSONObject props, String[] required) throws Exception {
        JSONObject f = new JSONObject();
        f.put("name", name);
        f.put("description", desc);
        JSONObject params = new JSONObject();
        params.put("type", "object");
        params.put("properties", props);
        JSONArray req = new JSONArray();
        if (required != null) for (String r : required) req.put(r);
        params.put("required", req);
        f.put("parameters", params);

        JSONObject tool = new JSONObject();
        tool.put("type", "function");
        tool.put("function", f);
        return tool;
    }

    private static JSONObject repoProp() throws Exception {
        return prop("string", "الريبو بصيغة owner/name. لو فاضي يستخدم الريبو المختار في التطبيق");
    }

    JSONArray schemas() throws Exception {
        JSONArray out = new JSONArray();

        JSONObject p;

        p = new JSONObject();
        out.put(fn("github_whoami", "بيانات حساب GitHub الحالي (اسم المستخدم، الاسم، عدد الريبوهات)", p, null));

        p = new JSONObject();
        p.put("limit", prop("integer", "عدد الريبوهات (افتراضي 20)"));
        out.put(fn("github_list_repos", "يسرد ريبوهات الحساب مرتبة بآخر تحديث", p, null));

        p = new JSONObject();
        p.put("name", prop("string", "اسم الريبو الجديد"));
        p.put("description", prop("string", "وصف مختصر"));
        p.put("private", prop("boolean", "خاص؟ (افتراضي true)"));
        out.put(fn("github_create_repo", "ينشئ ريبو جديد على الحساب", p, new String[]{"name"}));

        // ⚠ الأداة دي هي اللي بتخلي «اعملي لعبة APK» تتحقق فعلًا:
        // بتكتب مشروع أندرويد كامل (مانيفست + MainActivity + الـworkflow)
        // وبتشغّل البناء في خطوة واحدة. الوكيل بيكتب كود اللعبة جوّه الـactivity.
        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("app_name", prop("string", "اسم التطبيق اللي يظهر على الموبايل (عربي عادي)"));
        p.put("package_name", prop("string", "اسم الحزمة زي com.game.thief (حروف إنجليزي صغيرة)"));
        p.put("activity_java", prop("string", "كود MainActivity.java كامل — ده اللي فيه اللعبة/الواجهة. "
                + "لازم يبدأ بـpackage <package_name>; ومحتاج class اسمه Main يمتد Activity."));
        p.put("min_sdk", prop("integer", "أقل أندرويد مدعوم (افتراضي 23)"));
        out.put(fn("android_build_apk",
                "ينشئ مشروع أندرويد كامل (مانيفست + MainActivity + workflow بناء) ويشغّل البناء فورًا. "
                + "استخدمها لأي طلب تطبيق/لعبة APK — مش محتاج تكتب الـworkflow بنفسك.",
                p, new String[]{"app_name", "package_name", "activity_java"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("path", prop("string", "مسار المجلد داخل الريبو (فاضي = الجذر)"));
        p.put("ref", prop("string", "الفرع أو الـsha (اختياري)"));
        out.put(fn("github_list_files", "يسرد ملفات ومجلدات مسار في الريبو", p, null));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("path", prop("string", "مسار الملف"));
        p.put("ref", prop("string", "الفرع (اختياري)"));
        out.put(fn("github_read_file", "يقرأ محتوى ملف نصي من الريبو", p, new String[]{"path"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("path", prop("string", "مسار الملف"));
        p.put("content", prop("string", "المحتوى الكامل الجديد"));
        p.put("message", prop("string", "رسالة الـcommit"));
        p.put("branch", prop("string", "الفرع (اختياري)"));
        out.put(fn("github_write_file", "ينشئ أو يحدّث ملفًا بكوميت واحد", p, new String[]{"path", "content"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("message", prop("string", "رسالة الـcommit"));
        JSONObject files = new JSONObject();
        files.put("type", "array");
        files.put("description", "قائمة ملفات: [{path, content}]");
        files.put("items", prop("object", "كائن فيه path و content"));
        p.put("files", files);
        out.put(fn("github_write_files", "يكتب عدة ملفات، كل ملف بكوميت مستقل", p, new String[]{"files"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("path", prop("string", "مسار الملف"));
        p.put("message", prop("string", "رسالة الـcommit"));
        out.put(fn("github_delete_file", "يحذف ملفًا من الريبو", p, new String[]{"path"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        out.put(fn("github_list_workflows", "يسرد GitHub Actions workflows في الريبو", p, null));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("path", prop("string", "مسار الـworkflow (افتراضي .github/workflows/android-build.yml)"));
        out.put(fn("github_write_build_workflow",
                "يكتب workflow بناء أندرويد سليم جاهز (chmod للـgradlew، sdkmanager الجاهز، وgradle wrapper) — استخدمه بدل ما تكتب الـworkflow بإيدك",
                p, null));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("workflow", prop("string", "ملف الـworkflow (مثل build.yml) أو رقمه"));
        p.put("ref", prop("string", "الفرع (افتراضي main)"));
        p.put("inputs", prop("object", "مدخلات الـworkflow (اختياري)"));
        out.put(fn("github_run_workflow", "يشغّل workflow عبر workflow_dispatch", p, new String[]{"workflow"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("limit", prop("integer", "عدد التشغيلات (افتراضي 10)"));
        out.put(fn("github_list_runs", "يسرد آخر تشغيلات Actions", p, null));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("run_id", prop("integer", "رقم التشغيل"));
        out.put(fn("github_get_run", "تفاصيل تشغيل واحد: الحالة، المدة، الـjobs", p, new String[]{"run_id"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("run_id", prop("integer", "رقم التشغيل"));
        out.put(fn("github_build_log", "سجل آخر job فاشل في التشغيل (آخر جزء)", p, new String[]{"run_id"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("run_id", prop("integer", "رقم التشغيل"));
        out.put(fn("github_list_artifacts", "يسرد ملفات artifact الناتجة عن التشغيل", p, new String[]{"run_id"}));

        p = new JSONObject();
        p.put("repo", repoProp());
        p.put("artifact_id", prop("integer", "رقم الـartifact"));
        out.put(fn("github_download_artifact", "ينزّل الـartifact على الهاتف ويستخرج APK جاهز للتثبيت", p,
                new String[]{"artifact_id"}));

        return out;
    }

    // ---------- التنفيذ ----------

    String run(String name, JSONObject a) {
        if (a == null) a = new JSONObject();
        try {
            String out = dispatch(name, a);
            // تعديل حقيقي في الملفات = فرصة جديدة للتشغيل
            if (out != null && !out.startsWith("خطأ") && isWriteTool(name)) {
                s.resetDispatch(gh.repo(a.optString("repo", "")));
            }
            return out;
        } catch (Throwable t) {
            return "خطأ: " + GitHub.errText(t);
        }
    }

    private static boolean isWriteTool(String name) {
        return "github_write_file".equals(name) || "github_write_files".equals(name)
                || "github_delete_file".equals(name);
    }

    private String dispatch(String name, JSONObject a) throws Exception {
        {
            if ("github_whoami".equals(name)) return whoami();
            if ("github_list_repos".equals(name)) return listRepos(a);
            if ("github_create_repo".equals(name)) return createRepo(a);
            if ("github_list_files".equals(name)) return listFiles(a);
            if ("github_read_file".equals(name)) return readFile(a);
            if ("github_write_file".equals(name)) return writeFile(a);
            if ("github_write_files".equals(name)) return writeFiles(a);
            if ("github_delete_file".equals(name)) return deleteFile(a);
            if ("android_build_apk".equals(name)) return androidBuildApk(a);
            if ("github_write_build_workflow".equals(name)) return writeBuildWorkflow(a);
            if ("github_list_workflows".equals(name)) return listWorkflows(a);
            if ("github_run_workflow".equals(name)) return runWorkflow(a);
            if ("github_list_runs".equals(name)) return listRuns(a);
            if ("github_get_run".equals(name)) return getRun(a);
            if ("github_build_log".equals(name)) return buildLog(a);
            if ("github_list_artifacts".equals(name)) return listArtifacts(a);
            if ("github_download_artifact".equals(name)) return downloadArtifact(a);
            return "أداة غير معروفة: " + name;
        }
    }

    private String whoami() throws Exception {
        JSONObject u = gh.me();
        return "المستخدم: " + u.optString("login")
                + "\nالاسم: " + u.optString("name", "-")
                + "\nريبوهات عامة: " + u.optInt("public_repos") + " · خاصة: " + u.optInt("total_private_repos")
                + "\nالخطة: " + (u.optJSONObject("plan") == null ? "-" : u.optJSONObject("plan").optString("name"));
    }

    private String listRepos(JSONObject a) throws Exception {
        JSONArray arr = gh.repos(a.optInt("limit", 20));
        if (arr.length() == 0) return "مفيش ريبوهات ظاهرة للتوكن ده";
        StringBuilder sb = new StringBuilder("الريبوهات (" + arr.length() + "):\n");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject r = arr.getJSONObject(i);
            sb.append(i + 1).append(". ").append(r.optString("full_name"))
              .append(r.optBoolean("private") ? " [خاص]" : " [عام]")
              .append(" · ").append(r.optString("default_branch", "main"))
              .append(" · ").append(GitHub.head(r.optString("updated_at"), 10))
              .append('\n');
        }
        return sb.toString();
    }

    private String createRepo(JSONObject a) throws Exception {
        String name = a.optString("name", "").trim();
        if (name.isEmpty()) return "خطأ: اسم الريبو مطلوب";
        JSONObject r = gh.createRepo(name, a.optString("description", ""), a.optBoolean("private", true));
        s.setRepo(r.optString("full_name"));
        return "تم إنشاء الريبو: " + r.optString("full_name")
                + "\nالرابط: " + r.optString("html_url")
                + "\nالفرع الافتراضي: " + r.optString("default_branch", "main");
    }

    private String listFiles(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        JSONArray arr = gh.contents(repo, a.optString("path", ""), a.optString("ref", ""));
        if (arr.length() == 0) return "المسار فاضي في " + repo;
        StringBuilder sb = new StringBuilder(repo + " / " + a.optString("path", "") + "\n");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            sb.append("dir".equals(o.optString("type")) ? "[مجلد] " : "[ملف]  ")
              .append(o.optString("name"))
              .append("dir".equals(o.optString("type")) ? "" : "  (" + o.optInt("size") + " بايت)")
              .append('\n');
        }
        return sb.toString();
    }

    private String readFile(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        String path = a.optString("path", "");
        String txt = gh.readText(repo, path, a.optString("ref", ""));
        if (txt.length() > 12000) {
            return txt.substring(0, 12000) + "\n… (اتقص الملف، الطول الكلي " + txt.length() + " حرف)";
        }
        return txt;
    }

    private String writeFile(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        String path = a.optString("path", "");
        if (path.isEmpty()) return "خطأ: المسار مطلوب";
        JSONObject r = gh.writeFile(repo, path, a.optString("content", ""),
                a.optString("message", ""), a.optString("branch", ""));
        JSONObject commit = r.optJSONObject("commit");
        return "تم حفظ " + path + " في " + repo
                + (commit == null ? "" : "\ncommit: " + GitHub.head(commit.optString("sha"), 7))
                + (r.optString("content", "").isEmpty() ? "" : "\nsha: " + GitHub.head(
                        r.optJSONObject("content") == null ? "" : r.optJSONObject("content").optString("sha"), 7));
    }

    private String writeFiles(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        JSONArray files = a.optJSONArray("files");
        if (files == null || files.length() == 0) return "خطأ: مصفوفة files فاضية";
        String msg = a.optString("message", "");
        StringBuilder sb = new StringBuilder("نتيجة الكتابة في " + repo + ":\n");
        int ok = 0, bad = 0;
        for (int i = 0; i < files.length(); i++) {
            JSONObject f = files.optJSONObject(i);
            if (f == null) continue;
            String path = f.optString("path", "");
            try {
                gh.writeFile(repo, path, f.optString("content", ""), msg.isEmpty() ? null : msg, "");
                ok++;
                sb.append("✓ ").append(path).append('\n');
            } catch (Throwable t) {
                bad++;
                sb.append("✗ ").append(path).append(" — ").append(GitHub.errText(t)).append('\n');
            }
        }
        sb.append("نجح ").append(ok).append(" · فشل ").append(bad);
        return sb.toString();
    }

    private String deleteFile(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        String path = a.optString("path", "");
        gh.deleteFile(repo, path, a.optString("message", ""), "");
        return "تم حذف " + path + " من " + repo;
    }

    private String listWorkflows(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        JSONArray arr = gh.workflows(repo);
        if (arr.length() == 0) return "مفيش workflows في " + repo;
        StringBuilder sb = new StringBuilder("workflows في " + repo + ":\n");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject w = arr.getJSONObject(i);
            sb.append("• ").append(w.optString("name")).append(" — ")
              .append(w.optString("path")).append(" (id ").append(w.optLong("id")).append(")")
              .append(" · ").append(w.optString("state")).append('\n');
        }
        return sb.toString();
    }

    /** قالب البناء السليم من assets — مش نص بيتكتب بالإيد كل مرة */
    private String writeBuildWorkflow(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        String path = a.optString("path", "");
        if (path.isEmpty()) path = ".github/workflows/android-build.yml";
        String yml;
        try {
            java.io.InputStream is = assets.open("engine/android-build.yml");
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
            is.close();
            yml = new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "خطأ: قالب البناء مش موجود في التطبيق (" + t + ")";
        }
        gh.writeFile(repo, path, yml, "nadir: workflow بناء أندرويد", "");
        return "كتبت " + path + " في " + repo + "\n"
                + "القالب ده بيتعامل مع gradlew (chmod +x)، وsdkmanager الجاهز على الرنر، "
                + "وبيعمل gradle wrapper لو الـjar مش موجود.";
    }

    /**
     * ينشئ مشروع أندرويد كامل ويشغّل البناء في خطوة واحدة.
     *
     * ده الرد على «اعملي لعبة APK»: الوكيل بيكتب كود اللعبة في activity_java،
     * والأداة دي بتلفّه في مشروع جاهز للبناء — مانيفست، موردات، وworkflow
     * (aapt2 + javac + d8، بدون Gradle) — وبعدها تشغّله فورًا.
     */
    private String androidBuildApk(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        String appName = a.optString("app_name", "تطبيقي").trim();
        String pkg = a.optString("package_name", "").trim().toLowerCase();
        String java = a.optString("activity_java", "");
        int minSdk = a.optInt("min_sdk", 23);
        if (pkg.isEmpty()) {
            // من اسم الريبو: أحرف لاتينية صغيرة بس
            String tail = repo.contains("/") ? repo.substring(repo.indexOf('/') + 1) : repo;
            pkg = "com.nadir." + tail.toLowerCase().replaceAll("[^a-z0-9]", "");
        }
        if (!pkg.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) {
            return "خطأ: اسم الحزمة («" + pkg + "») لازم يكون زي com.game.thief — حروف إنجليزي صغيرة وأرقام ونقط بس";
        }
        if (java == null || java.trim().isEmpty()) {
            return "خطأ: activity_java فاضي — اكتب كود الواجهة/اللعبة كامل";
        }
        // تنضيف الكود: الموديلات بتحط حزمة/اسم كلاس مختلفين عن اللي إحنا عايزينه
        // فيفشل البناء من غير سبب واضح. بنصلّحها هنا بدل ما نرجع نلف لفة تانية.
        java = normalizeJava(java, pkg);
        if (java == null) {
            return "خطأ: مفيش class بيمتد Activity في الكود — لازم Main extends Activity";
        }

        StringBuilder sb = new StringBuilder("بناء تطبيق أندرويد في " + repo + ":\n");
        int ok = 0;

        // 1) المانيفست — theme كامل الشاشة، يدعم الاتجاهين
        String manifest = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
            + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
            + "    package=\"" + pkg + "\">\n"
            + "    <uses-permission android:name=\"android.permission.INTERNET\"/>\n"
            + "    <application android:label=\"" + escXml(appName) + "\"\n"
            + "        android:theme=\"@android:style/Theme.NoTitleBar.Fullscreen\"\n"
            + "        android:hardwareAccelerated=\"true\"\n"
            + "        android:allowBackup=\"false\">\n"
            + "        <activity android:name=\".Main\"\n"
            + "            android:exported=\"true\"\n"
            + "            android:screenOrientation=\"portrait\"\n"
            + "            android:configChanges=\"orientation|screenSize|keyboardHidden\">\n"
            + "            <intent-filter>\n"
            + "                <action android:name=\"android.intent.action.MAIN\"/>\n"
            + "                <category android:name=\"android.intent.category.LAUNCHER\"/>\n"
            + "            </intent-filter>\n"
            + "        </activity>\n"
            + "    </application>\n"
            + "</manifest>\n";

        // 2) مجلد جافا حسب الحزمة
        String srcDir = "src/" + pkg.replace('.', '/');
        gh.writeFile(repo, "AndroidManifest.xml", manifest, "nadir: مانيفست التطبيق", "");
        ok++;
        gh.writeFile(repo, srcDir + "/Main.java", java, "nadir: كود التطبيق", "");
        ok++;

        // 3) موردات بسيطة (اسم التطبيق)
        String strings = "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n"
            + "    <string name=\"app_name\">" + escXml(appName) + "</string>\n</resources>\n";
        try { gh.writeFile(repo, "res/values/strings.xml", strings, "nadir: موارد", ""); ok++; }
        catch (Throwable ignored) { }

        // 4) الـworkflow (القالب المضمون: بدون gradle)
        try {
            writeBuildWorkflow(a);
            ok++;
        } catch (Throwable t) {
            sb.append("⚠ الـworkflow ماتكتبش: ").append(GitHub.errText(t)).append('\n');
        }

        // 5) شغّل البناء واستنى لحد ما يخلص — كله جوه نفس الخطوة،
        // عشان المستخدم ما يشوفش «اتعمل» وبعدين مفيش APK.
        sb.append("✓ اتكتب ").append(ok).append(" ملف (مانيفست + كود + موارد + workflow)\n");
        sb.append("الحزمة: ").append(pkg).append(" · الحد الأدنى: أندرويد ").append(minSdk).append("+\n");

        long runId;
        try {
            gh.dispatch(repo, "android-build.yml", "main", null);
            sb.append("▶ اتبعت البناء على GitHub Actions — بستنى النتيجة…\n");
        } catch (Throwable t) {
            return sb.append("⚠ البناء مشتغلش أوتوماتيك (").append(GitHub.errText(t))
                    .append(") — استخدم github_run_workflow على android-build.yml.").toString();
        }
        // استنى أول تشغيل جديد يظهر (dispatch بياخد ثانية-ثانيتين)
        String beforeId = "";
        try {
            JSONArray runs0 = gh.runs(repo, 5);
            if (runs0.length() > 0) beforeId = String.valueOf(runs0.getJSONObject(0).optLong("id"));
        } catch (Throwable ignored) { }
        runId = 0;
        for (int i = 0; i < 10 && runId == 0; i++) {
            pause(2500);
            try {
                JSONArray rr = gh.runs(repo, 5);
                for (int k = 0; k < rr.length(); k++) {
                    JSONObject r = rr.getJSONObject(k);
                    if (String.valueOf(r.optLong("id")).equals(beforeId)) continue;
                    runId = r.optLong("id");
                    break;
                }
            } catch (Throwable ignored) { }
        }
        if (runId == 0) {
            return sb.append("ℹ التشغيل اتبعت بس لسه مش ظاهر في القائمة — قول للمستخدم يبعت «كمّل» ")
                    .append("وهتلاقيه بـ github_list_runs.").toString();
        }

        // poll لحد النهاية (أقصى ~3.5 دقيقة)
        String state = "", concl = "";
        for (int i = 0; i < 42; i++) {
            pause(5000);
            try {
                JSONObject r = gh.run(repo, runId);
                state = r.optString("status", "");
                concl = r.optString("conclusion", "");
            } catch (Throwable ignored) { }
            if ("completed".equals(state)) break;
        }
        if (!"completed".equals(state)) {
            return sb.append("⏳ البناء لسه شغال (تشغيل #").append(runId)
                    .append(") — قول للمستخدم يبعت «كمّل» وهنجيب الـAPK.").toString();
        }
        if (!"success".equals(concl)) {
            String log = "";
            try { log = gh.logText(repo, runId, 1600); } catch (Throwable ignored) { }
            String err = extractJavacError(log);
            sb.append("✗ البناء فشل (تشغيل #").append(runId).append(")\n");
            if (!err.isEmpty()) sb.append("سبب الفشل بالحرف:\n").append(err).append('\n');
            sb.append("— أصلح الكود في السطر اللي فيه الخطأ, وبعدين استدعِ android_build_apk تاني بنفس الاسم والحزمة ");
            sb.append("(هيكتب فوق الملف القديم ويبني من جديد). ممنوع تسيب المهمة من غير APK.");
            return sb.toString();
        }
        sb.append("✓ البناء نجح (تشغيل #").append(runId).append(")\n");

        // نزّل الـAPK على الهاتف فورًا + جهّز زر تثبيت
        try {
            JSONArray arts = gh.artifacts(repo, runId);
            if (arts.length() == 0) {
                return sb.append("⚠ البناء نجح بس مفيش artifact — قابل للفحص بـ github_build_log.").toString();
            }
            JSONObject a0 = arts.getJSONObject(0);
            String path = gh.downloadArtifact(filesDir, repo, a0.optLong("id"), a0.optString("name"));
            if (path != null && path.contains("/install/")) {
                sb.append("📦 الـAPK نزل على الهاتف: ").append(path).append('\n');
                sb.append("زر «تثبيت الـAPK» هيظهر تحت — دوس عليه وثبّت اللعبة/التطبيق.");
                installRequested = path;
            } else {
                sb.append("⚠ ").append(path);
            }
        } catch (Throwable t) {
            sb.append("⚠ البناء نجح بس التنزيل فشل: ").append(GitHub.errText(t));
        }
        return sb.toString();
    }

    /** آخر APK اتنزّل — الواجهة بتقراه عشان تفتح شاشة التثبيت */
    volatile String installRequested = null;

    private static void pause(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }


    /**
     * بيوحّد الكود على الشكل اللي المانيفست بيتوقعه: حزمة واحدة صح + class اسمه Main.
     * كل تعديلات الموديلات الغريبة بتتصحح هنا (حزمة تانية، MainActivity، extends Activity).
     * بيرجّع null لو مفيش Activity أصلًا.
     */
    private static String normalizeJava(String src, String pkg) {
        String code = src.replace("\r\n", "\n");

        // 1) شيل أي سطر package موجود (حتى لو فيه تعليق بعده)
        code = code.replaceAll("(?m)^\\s*package\\s+[a-zA-Z0-9_.]+\\s*;\\s*$", "").trim();

        // 2) اعرف اسم الكلاس اللي بيمتد Activity (سواء Main أو MainActivity أو غيره)
        java.util.regex.Pattern pat = java.util.regex.Pattern
                .compile("class\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+extends\\s+(?:android\\.app\\.)?(Activity|AppCompatActivity)");
        java.util.regex.Matcher m = pat.matcher(code);
        if (!m.find()) return null;
        String cls = m.group(1);

        // 3) غيّر اسمه لـMain في كل مكان (كلمة كاملة، مش جوه كلمة تانية)
        if (!"Main".equals(cls)) {
            code = code.replaceAll("\\b" + java.util.regex.Pattern.quote(cls) + "\\b", "Main");
        }
        // AppCompatActivity مش موجودة من غير مكتبة AndroidX — استبدلها بـActivity
        code = code.replace("extends AppCompatActivity", "extends Activity");

        // 4) أي استخدام لـR.* بيحتاج موارد مش موجودة — نشيل السطور دي بدل ما الـjavac يقع
        code = code.replaceAll("(?m)^\\s*[^\\n]*\\\\bR\\.[a-zA-Z0-9_]+\\.[a-zA-Z0-9_]+[^\\n]*\\n", "");

        // 5) الحزمة الصح في الأول
        return "package " + pkg + ";\n\n" + code;
    }

    /** بيستخرج سطور أخطاء javac من اللوج بدل ما نغرق الموديل في 1500 حرف */
    private static String extractJavacError(String log) {
        if (log == null || log.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        String[] lines = log.split("\n");
        int taken = 0;
        for (int i = 0; i < lines.length && taken < 12; i++) {
            String ln = lines[i];
            if (ln.contains("error:") || ln.contains("error;") || ln.contains(" error")) {
                // السطر + السطر اللي قبله (المكان)
                if (i > 0 && !lines[i - 1].trim().isEmpty() && taken < 12) {
                    out.append(lines[i - 1].trim()).append('\n'); taken++;
                }
                out.append(ln.trim()).append('\n'); taken++;
            }
        }
        if (out.length() == 0) {
            // مفيش javac error — آخر 8 سطور مفيدة
            int from = Math.max(0, lines.length - 8);
            for (int i = from; i < lines.length; i++) {
                String ln = lines[i].trim();
                if (!ln.isEmpty() && !ln.contains("##[group]") && !ln.contains("##[endgroup]"))
                    out.append(ln).append('\n');
            }
        }
        String s = out.toString();
        return s.length() > 900 ? s.substring(0, 900) : s;
    }
    /** يهرّب النص لـXML */
    private static String escXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }

    private String runWorkflow(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        String wf = a.optString("workflow", "");
        String ref = a.optString("ref", "main");
        if (wf.isEmpty()) return "خطأ: اسم الـworkflow مطلوب";
        gh.dispatch(repo, wf, ref, a.optJSONObject("inputs"));
        return "تم إرسال تشغيل " + wf + " على " + repo + " (الفرع " + ref + ").\n"
                + "استخدم github_list_runs لمتابعة الحالة، وبعد النجاح github_list_artifacts لتنزيل الناتج.";
    }

    private String listRuns(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        JSONArray arr = gh.runs(repo, a.optInt("limit", 10));
        if (arr.length() == 0) return "مفيش تشغيلات في " + repo;
        StringBuilder sb = new StringBuilder("آخر تشغيلات " + repo + ":\n");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject r = arr.getJSONObject(i);
            sb.append("• #").append(r.optLong("id")).append(" ").append(r.optString("name"))
              .append(" · ").append(r.optString("status"))
              .append(r.optString("conclusion", "").isEmpty() ? "" : " · " + r.optString("conclusion"))
              .append(" · ").append(r.optString("head_branch")).append('\n');
        }
        return sb.toString();
    }

    private String getRun(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        long id = a.optLong("run_id", 0);
        JSONObject r = gh.run(repo, id);
        StringBuilder sb = new StringBuilder();
        sb.append("تشغيل #").append(r.optLong("id")).append(" — ").append(r.optString("name")).append('\n')
          .append("الحالة: ").append(r.optString("status"))
          .append(r.optString("conclusion", "").isEmpty() ? "" : " · " + r.optString("conclusion")).append('\n')
          .append("الفرع: ").append(r.optString("head_branch")).append('\n')
          .append("بدأ: ").append(r.optString("created_at")).append('\n')
          .append("الرابط: ").append(r.optString("html_url")).append('\n');
        JSONArray jobs = gh.jobs(repo, id);
        sb.append("الوظائف:\n");
        for (int i = 0; i < jobs.length(); i++) {
            JSONObject j = jobs.getJSONObject(i);
            sb.append("• ").append(j.optString("name")).append(" → ").append(j.optString("conclusion", "؟")).append('\n');
        }
        return sb.toString();
    }

    private String buildLog(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        long id = a.optLong("run_id", 0);
        return gh.logText(repo, id, 5000);
    }

    private String listArtifacts(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        long id = a.optLong("run_id", 0);
        JSONArray arr = gh.artifacts(repo, id);
        if (arr.length() == 0) return "مفيش artifacts في التشغيل " + id;
        StringBuilder sb = new StringBuilder("artifacts التشغيل " + id + ":\n");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            sb.append("• ").append(o.optString("name"))
              .append(" (id ").append(o.optLong("id")).append(", ")
              .append(o.optLong("size_in_bytes") / 1024).append(" KB)\n");
        }
        return sb.toString();
    }

    private String downloadArtifact(JSONObject a) throws Exception {
        String repo = gh.repo(a.optString("repo", ""));
        long id = a.optLong("artifact_id", 0);
        String path = gh.downloadArtifact(filesDir, repo, id, a.optString("name", ""));
        if (path.startsWith("تم التنزيل")) return path;
        File f = new File(path);
        return "تم تنزيل الـartifact واستخراج APK: " + f.getName()
                + "\nالحجم: " + (f.length() / 1024) + " KB"
                + "\nالمسار: " + path
                + "\nالملف جاهز للتثبيت من مساحة العمل ← التشغيلات، أو من زر التثبيت في المحادثة.";
    }
}
