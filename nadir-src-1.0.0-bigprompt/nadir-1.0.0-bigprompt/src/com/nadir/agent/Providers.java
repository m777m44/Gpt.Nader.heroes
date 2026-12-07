package com.nadir.agent;

import java.util.ArrayList;
import java.util.List;

/** المزوّدون المجانيون وموديلاتهم (بدون مفاتيح) */
final class Providers {
    private Providers() { }

    /** كل موديل هنا مجاني وبدون مفتاح — مفيش مزوّد بيطلب key */
    static final String KILO_BASE = "https://ai-gateway.kilo.ai/api/v1";
    /** مزوّد احتياطي حقيقي: مجاني بدون مفتاح، ويدعم استدعاء الأدوات */
    static final String POLL_BASE = "https://text.pollinations.ai";
    static final String ZEN_BASE = "https://opencode.ai/zen/v1";

    static final class M {
        final String id, name, note;
        M(String id, String name, String note) { this.id = id; this.name = name; this.note = note; }
    }

    static final class P {
        final String id, label, hint, base;
        final List<M> models = new ArrayList<M>();
        P(String id, String label, String hint, String base) {
            this.id = id;
            this.label = label;
            this.hint = hint;
            this.base = base;
        }
        P add(String id, String name, String note) { models.add(new M(id, name, note)); return this; }
    }

    private static List<P> ALL;

    static List<P> all() {
        if (ALL != null) return ALL;
        List<P> l = new ArrayList<P>();

        P kilo = new P("kilo", "Kilo Gateway", "مجاني بدون مفتاح · 200 طلب/ساعة · يدعم الأدوات",
                KILO_BASE);
        kilo.add("nvidia/nemotron-3-ultra-550b-a55b:free", "Nemotron 3 Ultra 550B", "الأقوى في الكود")
            .add("baidu/ernie-5.5-flash-preview:free", "ERNIE 5.5 Flash", "قوي وسريع")
            .add("nvidia/nemotron-3.5-super-vl:free", "Nemotron 3.5 Super", "متوازن")
            .add("nvidia/nemotron-3.5-lightning:free", "Nemotron 3.5 Lightning", "أسرع وأضعف")
            .add("recursive/flint-v1.1:free", "Flint 1.1", "أبطأ شوية")
            .add("nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free", "Nemotron Nano Omni", "صغير · تفكير طويل")
            .add("liquid/lfm-3-1.7b:free", "LFM 1.7B", "موديل صغير")
            .add("particle-ai/particle-1:free", "Particle 1", "مشغول غالبًا");
        l.add(kilo);

        // ★ مزوّد احتياطي مختلف تمامًا — لو Kilo وقع أو وصلنا 429 متكرر،
        // الوكيل بيكمّل شغل هنا بدل ما يقول «كل الوكلاء خلصت».
        P poll = new P("poll", "Pollinations", "احتياطي مجاني · بدون مفتاح · بدون حدود ظاهرة",
                POLL_BASE);
        poll.add("openai", "Pollinations GPT", "موديل قوي · يدعم الأدوات")
            .add("mistral", "Pollinations Mistral", "بديل سريع");
        l.add(poll);

        // ⚠ opencode بيشتغل على Kilo مش Zen: Zen بينفد حده المجاني
        // (FreeUsageLimitError) وبعدها بيرجّع ردود فاضية — الوكيل بيبان «ضعيف»
        // وهو مش شغال أصلًا. Kilo شغال بدون مفتاح وبيرد دايمًا.
        P zen = new P("opencode", "OpenCode", "Kilo Gateway · بدون مفتاح · شغال دايمًا",
                KILO_BASE);
        zen.add("nvidia/nemotron-3.5-super-vl:free", "Nemotron 3.5 Super", "الأسرع والأذكى · ~2ث")
           .add("nvidia/nemotron-3-ultra-550b-a55b:free", "Nemotron 3 Ultra", "الأقوى · ~3-6ث")
           .add("kilo-auto/free", "Kilo Auto", "موزّع تلقائي")
           .add("liquid/lfm-3-1.7b:free", "LFM 3 (خفيف)", "أخف وأسرع")
           .add("recursive/flint-v1.1:free", "Flint 1.1", "بديل")
           .add("particle-ai/particle-1:free", "Particle 1", "بديل");
        l.add(zen);

        ALL = l;
        return ALL;
    }

    static P get(String id) {
        for (P p : all()) if (p.id.equals(id)) return p;
        return all().get(0);
    }

    static String labelOf(String providerId, String modelId) {
        for (M m : get(providerId).models) if (m.id.equals(modelId)) return m.name;
        return modelId == null ? "" : modelId;
    }
}
