import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LangTranslator {
    private static final Gson gson = new Gson();
    private static final OkHttpClient client = new OkHttpClient();

    // Full list of Minecraft locales
    private static final String[] MINECRAFT_LOCALES = {
            "en_us","en_gb","en_ca","en_au","en_nz","en_za",
            "af_za","ar_sa","ast_es","az_az","ba_ru","bar",
            "be_by","bg_bg","br_fr","bs_ba","ca_es","cs_cz",
            "cy_gb","da_dk","de_de","de_at","de_ch","el_gr",
            "es_ar","es_cl","es_ec","es_es","es_mx","es_uy",
            "es_ve","et_ee","eu_es","fa_ir","fi_fi","fo_fo",
            "fr_ca","fr_fr","fr_ch","ga_ie","gd_gb","gl_es",
            "haw_us","he_il","hi_in","hr_hr","hu_hu","hy_am",
            "id_id","ig_ng","is_is","it_it","ja_jp","ka_ge",
            "kk_kz","kn_in","ko_kr","la_la","lb_lu","lt_lt",
            "lv_lv","mk_mk","mn_mn","ms_my","mt_mt","nl_nl",
            "nn_no","no_no","pl_pl","pt_br","pt_pt","ro_ro",
            "ru_ru","sk_sk","sl_si","sq_al","sr_sp","sr_sp_latn",
            "sv_se","ta_in","th_th","tr_tr","uk_ua","vi_vn",
            "yi_de","yo_ng","zh_cn","zh_tw"
    };

    public static void main(String[] args) throws Exception {
        // 1. Load en_us.json
        Type mapType = new TypeToken<Map<String, String>>() {}.getType();
        Map<String, String> enData = gson.fromJson(new FileReader("en_us.json"), mapType);

        // 2. Translate into all locales
        for (String locale : MINECRAFT_LOCALES) {
            String langCode = locale.split("_")[0]; // take "fr" from "fr_fr"
            Map<String, String> translated = new HashMap<>();

            for (Map.Entry<String, String> entry : enData.entrySet()) {
                String key = entry.getKey();
                String text = entry.getValue();
                String translatedText = translate(text, langCode);
                translated.put(key, translatedText != null ? translatedText : text);
            }

            // 3. Write to JSON
            try (FileWriter writer = new FileWriter(locale + ".json")) {
                gson.toJson(translated, writer);
            }

            System.out.println("Generated " + locale + ".json");
        }
    }

    // Calls unofficial Google Translate API (no key required, but rate-limited)
    private static String translate(String text, String targetLang) {
        HttpUrl url = HttpUrl.parse("https://translate.googleapis.com/translate_a/single")
                .newBuilder()
                .addQueryParameter("client", "gtx")
                .addQueryParameter("sl", "en")
                .addQueryParameter("tl", targetLang)
                .addQueryParameter("dt", "t")
                .addQueryParameter("q", text)
                .build();

        Request request = new Request.Builder().url(url).get().build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) return null;

            // Response is like [[["Bonjour","Hello",null,null,1]],null,"en"]
            String body = response.body().string();
            List list = gson.fromJson(body, List.class);
            return (String) ((List) ((List) list.get(0)).get(0)).get(0);
        } catch (IOException e) {
            return null;
        }
    }
}
