package io.github.akiraaa47sketch.launcher.data

import android.content.pm.ApplicationInfo
import java.text.Normalizer

/** The folders of the app library, as the iPhone names them. */
enum class AppCategory(val title: String) {
    Social("Social"),
    Entertainment("Entretenimento"),
    Creativity("Criatividade"),
    Productivity("Produtividade e Finanças"),
    Utilities("Utilitários"),
    Reading("Informação e Leitura"),
    Health("Saúde e Boa Forma"),
    Education("Educação"),
    Travel("Viagens"),
    Shopping("Compras e Alimentos"),
    Games("Jogos"),
    Other("Outros"),
}

/**
 * Finds the folder of an app: first from a list of well-known apps, then from
 * the category the app declares, then from the words of its package and name.
 */
object AppCategories {

    fun of(
        packageName: String,
        label: String,
        declared: Int = ApplicationInfo.CATEGORY_UNDEFINED,
        isGame: Boolean = false,
        isSystem: Boolean = false,
    ): AppCategory {
        known(packageName)?.let { return it }
        declared(declared)?.let { return it }
        if (isGame) return AppCategory.Games
        byWords(packageName, label)?.let { return it }
        return if (isSystem) AppCategory.Utilities else AppCategory.Other
    }

    internal fun known(packageName: String): AppCategory? =
        Known[packageName] ?: KnownPrefixes.firstOrNull { (prefix, _) -> packageName.startsWith(prefix) }?.second

    private fun declared(category: Int): AppCategory? = when (category) {
        ApplicationInfo.CATEGORY_GAME -> AppCategory.Games
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCategory.Entertainment
        ApplicationInfo.CATEGORY_IMAGE -> AppCategory.Creativity
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.Social
        ApplicationInfo.CATEGORY_NEWS -> AppCategory.Reading
        ApplicationInfo.CATEGORY_MAPS -> AppCategory.Travel
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.Productivity
        CATEGORY_ACCESSIBILITY -> AppCategory.Utilities
        else -> null
    }

    /** ApplicationInfo.CATEGORY_ACCESSIBILITY (Android 12). */
    private const val CATEGORY_ACCESSIBILITY = 8

    private val Marks = Regex("\\p{Mn}+")
    private val Separators = Regex("[^a-z0-9]+")

    /** The words of the package and of the name, without accents, in lower case. */
    internal fun words(packageName: String, label: String): List<String> =
        Normalizer.normalize("$packageName $label", Normalizer.Form.NFD).replace(Marks, "").lowercase()
            .split(Separators).filter { it.isNotEmpty() }

    private fun byWords(packageName: String, label: String): AppCategory? {
        val words = words(packageName, label)
        return Rules.firstOrNull { rule -> words.any(rule::matches) }?.category
    }

    /**
     * Words that tell a category: [starts] begin a word, [inside] can be
     * anywhere in one, [exact] are whole words. The first rule that matches wins,
     * so the ones that could be mistaken go first (a bank before a shop).
     */
    private class Rule(
        val category: AppCategory,
        val starts: List<String>,
        val inside: List<String> = emptyList(),
        val exact: Set<String> = emptySet(),
    ) {
        fun matches(word: String) =
            word in exact || starts.any { word.startsWith(it) } || inside.any { word.contains(it) }
    }

    private val Rules = listOf(
        Rule(
            AppCategory.Productivity,
            starts = listOf(
                "bank", "banco", "banca", "finan", "wallet", "invest", "pay", "pagseguro", "pagbank", "pagamento",
                "money", "dinheiro", "credit", "credito", "cartao", "crypto", "cripto", "bitcoin", "binance",
                "corretora", "broker", "seguro", "insurance", "imposto", "irpf", "contabil", "fatura", "boleto",
                "emprestimo", "loan", "nubank", "itau", "bradesco", "santander", "caixa", "sicredi", "sicoob",
                "banrisul", "picpay", "mercadopago",
            ),
            inside = listOf("bank", "pay"),
            exact = setOf("pix", "cash", "tax", "xp", "c6", "btg"),
        ),
        Rule(
            AppCategory.Games,
            starts = listOf(
                "game", "jogos", "gaming", "puzzle", "casino", "cassino", "chess", "xadrez", "sudoku", "solitaire",
                "paciencia", "poker", "arcade", "racing", "shooter", "clash", "royale", "legends", "battle", "zombie",
                "dungeon", "tycoon", "simulator", "crossword", "cruzadas", "domino", "truco", "bingo", "minecraft",
                "roblox",
            ),
            inside = listOf("game"),
            exact = setOf("jogo", "rpg", "mmo", "slots", "idle", "ludo", "uno", "dama", "damas", "fps"),
        ),
        Rule(
            AppCategory.Social,
            starts = listOf(
                "messag", "messeng", "mensag", "chat", "social", "dating", "namoro", "tinder", "bumble", "badoo",
                "forum", "comunidade", "community", "dialer", "discador", "contact", "contato", "telefone", "phone",
                "calls", "caller", "voip", "whats", "telegram", "friend", "amigo", "meet",
            ),
            exact = setOf("sms", "mms", "call"),
        ),
        Rule(
            AppCategory.Creativity,
            starts = listOf(
                "photo", "foto", "camera", "gallery", "galeria", "edit", "draw", "desenh", "paint", "pintura",
                "sketch", "design", "collage", "colagem", "filter", "filtro", "selfie", "font", "logo", "animat",
                "montage", "slideshow", "sticker", "figurinha",
            ),
            inside = listOf("camera", "photo", "editor", "gallery"),
            exact = setOf("cam", "art", "gif"),
        ),
        Rule(
            AppCategory.Entertainment,
            starts = listOf(
                "video", "music", "musica", "radio", "podcast", "stream", "movie", "filme", "cinema", "anime",
                "series", "player", "karaoke", "novela", "spotify", "netflix", "deezer", "youtube", "twitch",
                "soundcloud", "entertain", "entreten", "comedy", "humor",
            ),
            inside = listOf("music", "video", "movie", "stream", "mp3"),
            exact = setOf("tv"),
        ),
        Rule(
            AppCategory.Health,
            starts = listOf(
                "health", "saude", "fitness", "fitbit", "workout", "treino", "academia", "running", "corrida",
                "yoga", "medit", "sleep", "diet", "nutri", "calori", "steps", "passos", "pedomet", "heart", "cardio",
                "period", "menstru", "pregnan", "gravidez", "gestante", "medic", "clinic", "hospital", "pharma",
                "farma", "drogaria", "vacina", "dental", "odonto", "terapia", "therapy", "strava", "headspace",
                "breath", "respira", "training",
            ),
            inside = listOf("health", "fitness", "saude"),
            exact = setOf("fit", "gym", "run", "sono", "med", "sus", "calm"),
        ),
        Rule(
            AppCategory.Education,
            starts = listOf(
                "educa", "learn", "aprend", "school", "escola", "curso", "course", "classroom", "aula", "study",
                "estud", "english", "ingles", "idioma", "language", "lingua", "matemat", "quiz", "vestibular",
                "faculdade", "universi", "college", "dictionar", "dicionario", "tutor", "flashcard", "duolingo",
                "brainly", "alura", "descomplica",
            ),
            inside = listOf("learn", "school", "escola", "educa"),
            exact = setOf("edu", "class", "math", "enem", "ead"),
        ),
        Rule(
            AppCategory.Reading,
            starts = listOf(
                "news", "noticia", "jornal", "journal", "newspaper", "revista", "magazine", "livro", "leitura",
                "comic", "quadrinho", "manga", "feed", "wiki", "bible", "biblia", "novel", "ebook", "kindle",
                "wattpad", "audiobook", "audible",
            ),
            inside = listOf("news", "noticia"),
            exact = setOf("read", "rss", "blog", "medium", "book", "books"),
        ),
        Rule(
            AppCategory.Travel,
            starts = listOf(
                "travel", "viage", "trip", "flight", "hotel", "hostel", "airline", "airport", "aeroporto", "aero",
                "map", "gps", "navigat", "navegacao", "transit", "transporte", "metro", "onibus", "busao", "taxi",
                "ride", "carona", "turismo", "passage", "rodoviaria", "mobility", "mobilidade", "bike", "scooter",
                "patinete", "train", "trem", "estaciona", "parking",
            ),
            exact = setOf("voo", "voos", "air", "bus", "car", "tour", "uber"),
        ),
        Rule(
            AppCategory.Shopping,
            starts = listOf(
                "shop", "store", "loja", "compra", "market", "mercado", "delivery", "entrega", "foods", "comida",
                "restaurant", "pizza", "burger", "lanche", "ifood", "cupom", "coupon", "cupon", "oferta", "deals",
                "promo", "cashback", "varejo", "supermerc", "atacad", "moda", "fashion", "roupa", "outlet", "pedido",
                "carrinho",
            ),
            inside = listOf("shop", "delivery", "market"),
            exact = setOf("food", "buy", "deal", "sale"),
        ),
        Rule(
            AppCategory.Productivity,
            starts = listOf(
                "email", "gmail", "outlook", "office", "document", "notes", "notas", "notepad", "bloco", "calendar",
                "calendario", "scan", "pdf", "cloud", "nuvem", "task", "tarefa", "todolist", "workspace", "trabalho",
                "meeting", "reuniao", "sheet", "planilha", "slide", "excel", "powerpoint", "memo", "organiz",
                "planner", "planej", "chatgpt", "copilot", "gemini", "notion", "evernote", "trello", "slack",
                "teams", "zoom",
            ),
            inside = listOf("office", "mail"),
            exact = setOf("mail", "docs", "doc", "note", "nota", "agenda", "drive", "todo", "work", "word", "keep", "ai", "gpt", "crm", "erp"),
        ),
        Rule(
            AppCategory.Utilities,
            starts = listOf(
                "setting", "config", "ajuste", "clock", "relogio", "alarm", "timer", "cronometro", "stopwatch",
                "calc", "files", "arquivo", "manager", "gerenci", "keyboard", "teclado", "launcher", "wallpaper",
                "papel", "theme", "temas", "vpn", "security", "seguranca", "antivirus", "virus", "clean", "limp",
                "battery", "bateria", "backup", "bluetooth", "wifi", "flashlight", "lanterna", "compass", "bussola",
                "weather", "clima", "qrcode", "barcode", "browser", "navegador", "chrome", "firefox", "opera",
                "brave", "translat", "tradut", "recorder", "gravador", "remote", "controle", "smart", "device",
                "dispositivo", "governo", "transfer", "download", "torrent", "terminal", "termux", "password",
                "senha", "authenticat", "autenticador", "printer", "impress", "mirror", "espelh", "wear", "buds",
            ),
            inside = listOf("setting", "launcher", "manager", "keyboard", "wallpaper"),
            exact = setOf("file", "tema", "qr", "gov", "home", "watch", "cast", "share", "sync"),
        ),
    )

    /** Apps people have, by package. */
    private val Known: Map<String, AppCategory> = buildMap {
        fun put(category: AppCategory, vararg packages: String) = packages.forEach { put(it, category) }
        put(
            AppCategory.Social,
            "com.whatsapp", "com.whatsapp.w4b", "com.instagram.android", "com.instagram.barcelona",
            "com.facebook.katana", "com.facebook.orca", "com.facebook.lite", "com.facebook.mlite",
            "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
            "com.zhiliaoapp.musically", "com.zhiliaoapp.musically.go", "com.ss.android.ugc.trill",
            "com.kwai.video", "com.twitter.android", "com.snapchat.android", "com.discord",
            "com.reddit.frontpage", "com.linkedin.android", "com.pinterest", "com.tumblr", "com.skype.raider",
            "jp.naver.line.android", "com.viber.voip", "org.thoughtcrime.securesms", "com.tinder",
            "com.bumble.app", "com.badoo.mobile", "com.google.android.apps.messaging",
            "com.samsung.android.messaging", "com.android.mms", "com.android.messaging",
            "com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer",
            "com.google.android.contacts", "com.samsung.android.app.contacts", "com.android.contacts",
            "com.google.android.apps.tachyon", "com.truecaller", "com.bereal.ft", "com.quora.android",
        )
        put(
            AppCategory.Entertainment,
            "com.google.android.youtube", "com.google.android.apps.youtube.music",
            "com.google.android.apps.youtube.kids", "com.netflix.mediaclient", "com.amazon.avod.thirdpartyclient",
            "com.disney.disneyplus", "com.hbo.hbonow", "com.wbd.stream", "com.globo.globotv", "com.spotify.music",
            "deezer.android.app", "com.amazon.mp3", "com.soundcloud.android", "com.apple.android.music",
            "com.shazam.android", "com.studiosol.palcomp3", "com.crunchyroll.crunchyroid", "tv.twitch.android.app",
            "com.cbs.app", "tv.pluto.android", "com.google.android.videos", "com.mxtech.videoplayer.ad",
            "org.videolan.vlc", "com.sec.android.app.music", "com.miui.player", "com.miui.videoplayer",
            "com.samsung.android.video", "com.aspiro.tidal", "com.google.android.apps.youtube.creator",
        )
        put(
            AppCategory.Creativity,
            "com.google.android.apps.photos", "com.google.android.apps.photosgo", "com.google.android.GoogleCamera",
            "com.sec.android.app.camera", "com.android.camera", "com.android.camera2", "com.motorola.camera",
            "com.motorola.camera2", "com.motorola.camera3", "com.oneplus.camera", "com.oplus.camera",
            "com.huawei.camera", "com.sec.android.gallery3d", "com.miui.gallery", "com.android.gallery3d",
            "com.coloros.gallery3d", "com.oneplus.gallery", "com.niksoftware.snapseed", "com.adobe.lrmobile",
            "com.adobe.psmobile", "com.picsart.studio", "com.lemon.lvoverseas", "com.camerasideas.instashot",
            "com.vsco.cam", "com.canva.editor", "com.bigwinepot.nwdn.international",
        )
        put(
            AppCategory.Productivity,
            "com.google.android.gm", "com.microsoft.office.outlook", "com.google.android.apps.docs",
            "com.google.android.apps.docs.editors.docs", "com.google.android.apps.docs.editors.sheets",
            "com.google.android.apps.docs.editors.slides", "com.google.android.calendar",
            "com.samsung.android.calendar", "com.google.android.keep", "com.samsung.android.app.notes",
            "notion.id", "com.evernote", "com.microsoft.office.officehubrow", "com.microsoft.office.word",
            "com.microsoft.office.excel", "com.microsoft.office.powerpoint", "com.microsoft.teams",
            "us.zoom.videomeetings", "com.Slack", "com.trello", "com.todoist", "com.dropbox.android",
            "com.microsoft.skydrive", "com.adobe.reader", "com.intsig.camscanner", "com.google.android.apps.tasks",
            "com.microsoft.todos", "com.google.android.apps.dynamite", "com.openai.chatgpt", "com.anthropic.claude",
            "com.google.android.apps.bard", "com.microsoft.copilot",
            // banks and money
            "com.nu.production", "com.itau", "com.bradesco", "br.com.bb.android", "br.com.gabba.Caixa",
            "br.gov.caixa.tem", "com.santander.app", "br.com.intermedium", "com.picpay", "com.mercadopago.wallet",
            "com.c6bank.app", "br.com.uol.ps.myaccount", "br.com.bradesco.next", "br.com.neon",
            "com.paypal.android.p2pmobile", "com.google.android.apps.walletnfcrel", "com.samsung.android.spay",
            "br.com.serasaexperian.consumidor", "com.binance.dev",
        )
        put(
            AppCategory.Utilities,
            "com.android.settings", "com.google.android.deskclock", "com.sec.android.app.clockpackage",
            "com.android.deskclock", "com.google.android.calculator", "com.sec.android.app.popupcalculator",
            "com.android.calculator2", "com.miui.calculator", "com.google.android.apps.nbu.files",
            "com.google.android.documentsui", "com.sec.android.app.myfiles", "com.android.documentsui",
            "com.android.vending", "com.google.android.googlequicksearchbox", "com.android.chrome",
            "org.mozilla.firefox", "com.opera.browser", "com.brave.browser", "com.microsoft.emmx",
            "com.sec.android.app.sbrowser", "com.duckduckgo.mobile.android", "com.google.android.apps.authenticator2",
            "com.google.android.apps.translate", "com.google.android.apps.recorder", "com.sec.android.app.voicenote",
            "com.google.android.apps.googleassistant", "com.google.ar.lens", "com.google.android.apps.subscriptions.red",
            "com.google.android.apps.chromecast.app", "com.samsung.android.oneconnect", "com.xiaomi.smarthome",
            "br.gov.meugovbr", "com.google.android.apps.wellbeing", "com.samsung.android.app.watchmanager",
            "com.sec.android.app.samsungapps", "com.xiaomi.mipicks", "com.huawei.appmarket", "org.fdroid.fdroid",
            "com.aurora.store",
        )
        put(
            AppCategory.Reading,
            "com.google.android.apps.magazines", "com.google.android.apps.books", "com.amazon.kindle",
            "com.audible.application", "flipboard.app", "com.medium.reader", "wp.wattpad", "org.wikipedia",
            "com.cnn.mobile.android.phone", "com.nytimes.android",
        )
        put(
            AppCategory.Health,
            "com.google.android.apps.fitness", "com.sec.android.app.shealth", "com.strava", "com.nike.plusgps",
            "com.calm.android", "com.getsomeheadspace.android", "org.iggymedia.periodtracker",
            "com.myfitnesspal.android", "com.xiaomi.wearable", "com.huami.watch.hmwatchmanager", "com.huawei.health",
            "com.fitbit.FitbitMobile",
        )
        put(
            AppCategory.Education,
            "com.duolingo", "com.google.android.apps.classroom", "org.khanacademy.android", "com.microblink.photomath",
            "co.brainly", "org.coursera.android", "com.udemy.android", "com.quizlet.quizletandroid",
        )
        put(
            AppCategory.Travel,
            "com.google.android.apps.maps", "com.waze", "com.ubercab", "com.taxis99", "sinet.startup.inDriver",
            "com.tranzmate", "com.citymapper.app.release", "com.airbnb.android", "com.booking", "br.com.voeazul",
            "com.tripadvisor.tripadvisor", "com.trivago", "com.google.earth",
        )
        put(
            AppCategory.Shopping,
            "com.mercadolibre", "com.shopee.br", "com.alibaba.aliexpresshd", "com.amazon.mShop.android.shopping",
            "com.luizalabs.mlapp", "com.b2w.americanas", "br.com.brainweb.ifood", "com.grability.rappi",
            "com.ubercab.eats", "com.zzkko", "com.einnovation.temu", "com.schibsted.bomnegocio.androidApp",
        )
        put(
            AppCategory.Games,
            "com.dts.freefireth", "com.dts.freefiremax", "com.roblox.client", "com.mojang.minecraftpe",
            "com.kiloo.subwaysurf", "com.tencent.ig", "com.activision.callofduty.shooter", "com.miHoYo.GenshinImpact",
            "com.innersloth.spacemafia", "com.nianticlabs.pokemongo", "com.miniclip.eightballpool",
            "com.kitkagames.fallbuddies", "jp.konami.pesam", "com.ea.gp.fifamobile", "com.google.android.play.games",
        )
    }

    /** Whole families of apps. */
    private val KnownPrefixes: List<Pair<String, AppCategory>> = listOf(
        "com.supercell." to AppCategory.Games,
        "com.king." to AppCategory.Games,
        "com.gameloft." to AppCategory.Games,
        "com.ea." to AppCategory.Games,
        "com.rovio." to AppCategory.Games,
        "com.zynga." to AppCategory.Games,
        "com.outfit7." to AppCategory.Games,
        "com.playrix." to AppCategory.Games,
        "com.miniclip." to AppCategory.Games,
        "com.garena." to AppCategory.Games,
        "com.netmarble." to AppCategory.Games,
        "com.miHoYo." to AppCategory.Games,
        "com.HoYoverse." to AppCategory.Games,
        "com.microsoft.office." to AppCategory.Productivity,
        "com.google.android.apps.docs" to AppCategory.Productivity,
        "com.adobe." to AppCategory.Creativity,
    )
}
