package com.example.offlineplayer

import android.content.res.Resources
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Interface language code. Read from composables, so changing it redraws the screen. */
object I18n {
    var lang by mutableStateOf("ru")
}

/** Languages: code to name in the language itself. The order matches the translation table. */
val LANGUAGES = listOf(
    "ru" to "Русский",
    "en" to "English",
    "uk" to "Українська",
    "zh" to "中文",
    "hi" to "हिन्दी",
    "es" to "Español",
    "fr" to "Français",
    "ar" to "العربية",
    "bn" to "বাংলা",
    "pt" to "Português",
    "ur" to "اردو"
)

/** The setting that follows the language of the phone. */
const val SYSTEM_LANGUAGE = "system"

/** The phone's language, or English if the app does not speak it. */
fun systemLanguage(): String {
    val phone = Resources.getSystem().configuration.locales[0].language
    return if (LANGUAGES.any { it.first == phone }) phone else "en"
}

fun resolveLanguage(choice: String): String = if (choice == SYSTEM_LANGUAGE) systemLanguage() else choice

/** Translates a Russian text into the current language. Falls back to the Russian text. */
fun tr(key: String): String {
    val row = STRINGS[key] ?: return key
    val index = LANGUAGES.indexOfFirst { it.first == I18n.lang }.coerceAtLeast(0)
    return row.getOrNull(index)?.takeIf { it.isNotEmpty() } ?: key
}

private val STRINGS: Map<String, Array<String>> = mapOf(
    "Как в системе" to arrayOf("Как в системе", "System default", "Як у системі", "跟随系统", "सिस्टम जैसा", "Como en el sistema", "Comme le système", "حسب النظام", "সিস্টেম অনুযায়ী", "Igual ao sistema", "سسٹم کے مطابق"),
    "Настроить" to arrayOf("Настроить", "Adjust", "Налаштувати", "调整", "समायोजित करें", "Ajustar", "Ajuster", "ضبط", "সামঞ্জস্য", "Ajustar", "ترتیب دیں"),
    "Потяните за кружок или двигайте ползунок" to arrayOf("Потяните за кружок или двигайте ползунок", "Drag the round handle or move the slider", "Потягніть за кружок або рухайте повзунок", "拖动圆点或滑块", "गोल हैंडल खींचें या स्लाइडर हिलाएँ", "Arrastra el círculo o mueve el control", "Faites glisser le rond ou le curseur", "اسحب المقبض الدائري أو حرّك المنزلق", "গোল হাতল টানুন বা স্লাইডার সরান", "Arraste o círculo ou mova o controle", "گول ہینڈل کھینچیں یا سلائیڈر ہلائیں"),
    "Shazam не узнал этот трек" to arrayOf("Shazam не узнал этот трек", "Shazam did not recognise this track", "Shazam не впізнав цей трек", "Shazam 未能识别这首歌", "Shazam इस ट्रैक को नहीं पहचान सका", "Shazam no reconoció esta pista", "Shazam n’a pas reconnu ce titre", "لم يتعرّف Shazam على هذا المقطع", "Shazam এই ট্র্যাকটি চিনতে পারেনি", "O Shazam não reconheceu esta faixa", "Shazam اس ٹریک کو پہچان نہیں سکا"),
    "Музыка, плейлисты и настройки хранятся только на этом телефоне. Для поиска текстов название и исполнитель отправляются в LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes и в добавленные вами API. Если по названию текст не найден, в Shazam отправляется звуковой отпечаток фрагмента трека, но не сам звук." to arrayOf("Музыка, плейлисты и настройки хранятся только на этом телефоне. Для поиска текстов название и исполнитель отправляются в LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes и в добавленные вами API. Если по названию текст не найден, в Shazam отправляется звуковой отпечаток фрагмента трека, но не сам звук.", "Music, playlists and settings stay on this phone only. To find lyrics, the title and artist are sent to LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes and the APIs you added. If nothing is found by name, a sound fingerprint of a piece of the track is sent to Shazam, not the sound itself.", "Музика, плейлисти та налаштування зберігаються лише на цьому телефоні. Для пошуку текстів назва й виконавець надсилаються в LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes та додані вами API. Якщо за назвою текст не знайдено, у Shazam надсилається звуковий відбиток уривка треку, а не сам звук.", "音乐、播放列表和设置仅保存在本机。查找歌词时，歌名和歌手会发送到 LRCLIB、NetEase、Kugou、lyrics.ovh、iTunes 以及您添加的 API。如果按名称找不到歌词，会向 Shazam 发送歌曲片段的声纹，而不是声音本身。", "संगीत, प्लेलिस्ट और सेटिंग्स केवल इसी फ़ोन में रहती हैं। बोल खोजने के लिए शीर्षक और कलाकार LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes और आपके जोड़े API को भेजे जाते हैं। नाम से कुछ न मिले तो Shazam को ट्रैक के एक हिस्से का ध्वनि-फ़िंगरप्रिंट भेजा जाता है, आवाज़ नहीं।", "La música, las listas y los ajustes se guardan solo en este teléfono. Para buscar letras, el título y el artista se envían a LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes y las API que añadiste. Si no se encuentra por el nombre, se envía a Shazam una huella sonora de un fragmento, no el sonido.", "La musique, les playlists et les réglages restent sur ce téléphone. Pour chercher les paroles, le titre et l’artiste sont envoyés à LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes et aux API ajoutées. Si rien n’est trouvé par le nom, une empreinte sonore d’un extrait est envoyée à Shazam, pas le son.", "تبقى الموسيقى وقوائم التشغيل والإعدادات على هذا الهاتف فقط. للبحث عن الكلمات يُرسل العنوان والفنان إلى LRCLIB وNetEase وKugou وlyrics.ovh وiTunes والواجهات التي أضفتها. إذا لم يُعثر عليها بالاسم تُرسل إلى Shazam بصمة صوتية لجزء من المقطع، لا الصوت نفسه.", "সঙ্গীত, প্লেলিস্ট ও সেটিংস শুধু এই ফোনেই থাকে। গানের কথা খুঁজতে শিরোনাম ও শিল্পীর নাম LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes ও আপনার যোগ করা API-তে পাঠানো হয়। নাম দিয়ে না পেলে Shazam-এ ট্র্যাকের একাংশের শব্দ-ছাপ পাঠানো হয়, শব্দ নয়।", "Músicas, playlists e ajustes ficam só neste telefone. Para buscar letras, o título e o artista são enviados a LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes e às APIs que você adicionou. Se nada for achado pelo nome, o Shazam recebe uma impressão sonora de um trecho, não o áudio.", "موسیقی، پلے لسٹس اور ترتیبات صرف اسی فون میں رہتی ہیں۔ بول تلاش کرنے کے لیے عنوان اور فنکار LRCLIB، NetEase، Kugou، lyrics.ovh، iTunes اور آپ کے شامل کردہ API کو بھیجے جاتے ہیں۔ نام سے نہ ملے تو Shazam کو ٹریک کے ایک حصے کا صوتی فنگر پرنٹ بھیجا جاتا ہے، آواز نہیں۔"),
    "Основной цвет" to arrayOf("Основной цвет", "Accent colour", "Основний колір", "主题色", "मुख्य रंग", "Color principal", "Couleur principale", "اللون الأساسي", "প্রধান রং", "Cor principal", "بنیادی رنگ"),
    "Распознать на слух" to arrayOf("Распознать на слух", "Recognise by ear", "Розпізнати на слух", "听音识别", "सुनकर पहचानें", "Reconocer de oído", "Reconnaître à l'oreille", "التعرف بالسمع", "শুনে চিনুন", "Reconhecer de ouvido", "سن کر پہچانیں"),
    "Слушаю трек..." to arrayOf("Слушаю трек...", "Listening to the track...", "Слухаю трек...", "正在聆听歌曲...", "ट्रैक सुन रहे हैं...", "Escuchando la pista...", "Écoute du titre...", "جارٍ الاستماع إلى المقطع...", "ট্র্যাক শোনা হচ্ছে...", "Ouvindo a faixa...", "ٹریک سنا جا رہا ہے..."),
    "Не удалось прочитать файл" to arrayOf("Не удалось прочитать файл", "Could not read the file", "Не вдалося прочитати файл", "无法读取文件", "फ़ाइल पढ़ी नहीं जा सकी", "No se pudo leer el archivo", "Impossible de lire le fichier", "تعذرت قراءة الملف", "ফাইল পড়া যায়নি", "Não foi possível ler o arquivo", "فائل پڑھی نہیں جا سکی"),
    "Нет связи с сервисом" to arrayOf("Нет связи с сервисом", "Could not reach the service", "Немає зв'язку із сервісом", "无法连接服务", "सेवा से संपर्क नहीं हो सका", "Sin conexión con el servicio", "Service injoignable", "تعذر الاتصال بالخدمة", "পরিষেবার সাথে সংযোগ নেই", "Sem conexão com o serviço", "سروس سے رابطہ نہیں ہو سکا"),
    "На слух" to arrayOf("На слух", "By ear", "На слух", "听写", "सुनकर", "De oído", "À l'oreille", "بالسمع", "শুনে", "De ouvido", "سن کر"),
    "Для разработчика" to arrayOf("Для разработчика", "Developer", "Для розробника", "开发者", "डेवलपर", "Desarrollador", "Développeur", "المطور", "ডেভেলপার", "Desenvolvedor", "ڈیولپر"),
    "Свои API для текстов" to arrayOf("Свои API для текстов", "Your own lyrics APIs", "Власні API для текстів", "自定义歌词 API", "बोल के लिए अपने API", "Tus APIs de letras", "Vos API de paroles", "واجهات الكلمات الخاصة بك", "গানের কথার নিজস্ব API", "Suas APIs de letras", "بول کے لیے اپنے API"),
    "Меню разработчика открыто: смотри в настройках" to arrayOf("Меню разработчика открыто: смотри в настройках", "Developer menu unlocked: see Settings", "Меню розробника відкрито: дивись у налаштуваннях", "开发者菜单已开启，请查看设置", "डेवलपर मेनू खुल गया: सेटिंग्स देखें", "Menú de desarrollador activado: mira en Ajustes", "Menu développeur activé : voir Paramètres", "فُتحت قائمة المطور: انظر الإعدادات", "ডেভেলপার মেনু খোলা হয়েছে: সেটিংস দেখুন", "Menu do desenvolvedor liberado: veja em Configurações", "ڈیولپر مینو کھل گیا: ترتیبات دیکھیں"),
    "В адресе пиши {artist}, {title}, {duration}. Ответ: LRC, простой текст или JSON." to arrayOf("В адресе пиши {artist}, {title}, {duration}. Ответ: LRC, простой текст или JSON.", "Use {artist}, {title}, {duration} in the address. Answer: LRC, plain text or JSON.", "В адресі пиши {artist}, {title}, {duration}. Відповідь: LRC, простий текст або JSON.", "地址中可使用 {artist}、{title}、{duration}。返回：LRC、纯文本或 JSON。", "पते में {artist}, {title}, {duration} लिखें। जवाब: LRC, सादा टेक्स्ट या JSON।", "Usa {artist}, {title}, {duration} en la dirección. Respuesta: LRC, texto o JSON.", "Utilisez {artist}, {title}, {duration} dans l'adresse. Réponse : LRC, texte ou JSON.", "استخدم {artist} و{title} و{duration} في العنوان. الرد: LRC أو نص أو JSON.", "ঠিকানায় {artist}, {title}, {duration} লিখুন। উত্তর: LRC, সাধারণ লেখা বা JSON।", "Use {artist}, {title}, {duration} no endereço. Resposta: LRC, texto ou JSON.", "پتے میں {artist}، {title}، {duration} لکھیں۔ جواب: LRC، سادہ متن یا JSON۔"),
    "Проверить" to arrayOf("Проверить", "Test", "Перевірити", "测试", "जाँचें", "Probar", "Tester", "اختبار", "পরীক্ষা", "Testar", "جانچیں"),
    "Заголовок (необязательно), например Authorization: Bearer ..." to arrayOf("Заголовок (необязательно), например Authorization: Bearer ...", "Header (optional), e.g. Authorization: Bearer ...", "Заголовок (необов'язково), наприклад Authorization: Bearer ...", "请求头（可选），如 Authorization: Bearer ...", "हेडर (वैकल्पिक), जैसे Authorization: Bearer ...", "Cabecera (opcional), p. ej. Authorization: Bearer ...", "En-tête (facultatif), ex. Authorization: Bearer ...", "الترويسة (اختياري)، مثل Authorization: Bearer ...", "হেডার (ঐচ্ছিক), যেমন Authorization: Bearer ...", "Cabeçalho (opcional), ex.: Authorization: Bearer ...", "ہیڈر (اختیاری)، مثلاً Authorization: Bearer ..."),
    "Добавить API" to arrayOf("Добавить API", "Add API", "Додати API", "添加 API", "API जोड़ें", "Añadir API", "Ajouter l'API", "إضافة API", "API যোগ করুন", "Adicionar API", "API شامل کریں"),
    "Адрес должен начинаться с https://" to arrayOf("Адрес должен начинаться с https://", "The address must start with https://", "Адреса має починатися з https://", "地址必须以 https:// 开头", "पता https:// से शुरू होना चाहिए", "La dirección debe empezar por https://", "L'adresse doit commencer par https://", "يجب أن يبدأ العنوان بـ https://", "ঠিকানা https:// দিয়ে শুরু হতে হবে", "O endereço deve começar com https://", "پتہ https:// سے شروع ہونا چاہیے"),
    "Обновить журнал поиска" to arrayOf("Обновить журнал поиска", "Refresh the search log", "Оновити журнал пошуку", "刷新搜索日志", "खोज लॉग ताज़ा करें", "Actualizar el registro", "Actualiser le journal", "تحديث سجل البحث", "অনুসন্ধান লগ রিফ্রেশ", "Atualizar o registro", "تلاش کا لاگ تازہ کریں"),
    "Скрыть это меню" to arrayOf("Скрыть это меню", "Hide this menu", "Сховати це меню", "隐藏此菜单", "यह मेनू छिपाएँ", "Ocultar este menú", "Masquer ce menu", "إخفاء هذه القائمة", "এই মেনু লুকান", "Ocultar este menu", "یہ مینو چھپائیں"),
    "Все треки" to arrayOf("Все треки", "All tracks", "Усі треки", "所有歌曲", "सभी ट्रैक", "Todas las pistas", "Tous les titres", "كل المقاطع", "সব ট্র্যাক", "Todas as faixas", "تمام ٹریکس"),
    "Плейлисты" to arrayOf("Плейлисты", "Playlists", "Плейлисти", "播放列表", "प्लेलिस्ट", "Listas", "Playlists", "قوائم التشغيل", "প্লেলিস্ট", "Playlists", "پلے لسٹس"),
    "треков" to arrayOf("треков", "tracks", "треків", "首", "ट्रैक", "pistas", "titres", "مقطع", "ট্র্যাক", "faixas", "ٹریکس"),
    "Слушать" to arrayOf("Слушать", "Play", "Слухати", "播放", "सुनें", "Reproducir", "Écouter", "استماع", "শুনুন", "Ouvir", "سنیں"),
    "Перемешать" to arrayOf("Перемешать", "Shuffle", "Перемішати", "随机播放", "शफ़ल करें", "Aleatorio", "Aléatoire", "خلط", "এলোমেলো", "Aleatório", "شفل کریں"),
    "Поиск по скачанным трекам..." to arrayOf("Поиск по скачанным трекам...", "Search downloaded tracks...", "Пошук завантажених треків...", "搜索已下载的歌曲...", "डाउनलोड किए गए ट्रैक खोजें...", "Buscar pistas descargadas...", "Rechercher des titres téléchargés...", "ابحث في المقاطع المحملة...", "ডাউনলোড করা ট্র্যাক খুঁজুন...", "Pesquisar faixas baixadas...", "ڈاؤن لوڈ شدہ ٹریکس تلاش کریں..."),
    "Вставить плейлист из файла" to arrayOf("Вставить плейлист из файла", "Import playlist from file", "Імпортувати плейлист з файлу", "从文件导入播放列表", "फ़ाइल से प्लेलिस्ट आयात करें", "Importar lista desde archivo", "Importer une playlist depuis un fichier", "استيراد قائمة تشغيل من ملف", "ফাইল থেকে প্লেলিস্ট আমদানি করুন", "Importar playlist de arquivo", "فائل سے پلے لسٹ درآمد کریں"),
    "Новый плейлист" to arrayOf("Новый плейлист", "New playlist", "Новий плейлист", "新建播放列表", "नई प्लेलिस्ट", "Nueva lista", "Nouvelle playlist", "قائمة تشغيل جديدة", "নতুন প্লেলিস্ট", "Nova playlist", "نئی پلے لسٹ"),
    "Название" to arrayOf("Название", "Name", "Назва", "名称", "नाम", "Nombre", "Nom", "الاسم", "নাম", "Nome", "نام"),
    "Создать" to arrayOf("Создать", "Create", "Створити", "创建", "बनाएँ", "Crear", "Créer", "إنشاء", "তৈরি করুন", "Criar", "بنائیں"),
    "Отмена" to arrayOf("Отмена", "Cancel", "Скасувати", "取消", "रद्द करें", "Cancelar", "Annuler", "إلغاء", "বাতিল", "Cancelar", "منسوخ"),
    "Удалить" to arrayOf("Удалить", "Delete", "Видалити", "删除", "हटाएँ", "Eliminar", "Supprimer", "حذف", "মুছুন", "Excluir", "حذف کریں"),
    "Удалить плейлист?" to arrayOf("Удалить плейлист?", "Delete playlist?", "Видалити плейлист?", "删除播放列表？", "प्लेलिस्ट हटाएँ?", "¿Eliminar lista?", "Supprimer la playlist ?", "حذف قائمة التشغيل؟", "প্লেলিস্ট মুছবেন?", "Excluir playlist?", "پلے لسٹ حذف کریں؟"),
    "Играть" to arrayOf("Играть", "Play", "Грати", "播放", "चलाएँ", "Reproducir", "Lire", "تشغيل", "চালান", "Tocar", "چلائیں"),
    "Добавить трек" to arrayOf("Добавить трек", "Add track", "Додати трек", "添加歌曲", "ट्रैक जोड़ें", "Añadir pista", "Ajouter un titre", "إضافة مقطع", "ট্র্যাক যোগ করুন", "Adicionar faixa", "ٹریک شامل کریں"),
    "Настроить порядок" to arrayOf("Настроить порядок", "Set order", "Налаштувати порядок", "设置顺序", "क्रम सेट करें", "Ordenar pistas", "Régler l'ordre", "ضبط الترتيب", "ক্রম ঠিক করুন", "Definir ordem", "ترتیب طے کریں"),
    "Готово" to arrayOf("Готово", "Done", "Готово", "完成", "हो गया", "Listo", "Terminé", "تم", "হয়েছে", "Pronto", "ہو گیا"),
    "Поделиться плейлистом" to arrayOf("Поделиться плейлистом", "Share playlist", "Поділитися плейлистом", "分享播放列表", "प्लेलिस्ट साझा करें", "Compartir lista", "Partager la playlist", "مشاركة قائمة التشغيل", "প্লেলিস্ট শেয়ার করুন", "Compartilhar playlist", "پلے لسٹ شیئر کریں"),
    "Офлайн" to arrayOf("Офлайн", "Offline", "Офлайн", "离线", "ऑफ़लाइन", "Sin conexión", "Hors ligne", "دون اتصال", "অফলাইন", "Offline", "آف لائن"),
    "Свернуть" to arrayOf("Свернуть", "Minimize", "Згорнути", "收起", "छोटा करें", "Minimizar", "Réduire", "تصغير", "ছোট করুন", "Minimizar", "چھوٹا کریں"),
    "Назад" to arrayOf("Назад", "Back", "Назад", "返回", "वापस", "Atrás", "Retour", "رجوع", "পিছনে", "Voltar", "واپس"),
    "Пауза/Играть" to arrayOf("Пауза/Играть", "Pause/Play", "Пауза/Грати", "暂停/播放", "रोकें/चलाएँ", "Pausa/Reproducir", "Pause/Lecture", "إيقاف مؤقت/تشغيل", "বিরতি/চালান", "Pausar/Tocar", "روکیں/چلائیں"),
    "Далее" to arrayOf("Далее", "Next", "Далі", "下一首", "अगला", "Siguiente", "Suivant", "التالي", "পরবর্তী", "Próxima", "اگلا"),
    "Выше" to arrayOf("Выше", "Up", "Вище", "上移", "ऊपर", "Subir", "Monter", "لأعلى", "উপরে", "Subir", "اوپر"),
    "Ниже" to arrayOf("Ниже", "Down", "Нижче", "下移", "नीचे", "Bajar", "Descendre", "لأسفل", "নিচে", "Descer", "نیچے"),
    "В любимые" to arrayOf("В любимые", "Add to favourites", "До улюблених", "添加到收藏", "पसंदीदा में जोड़ें", "Añadir a favoritos", "Ajouter aux favoris", "إضافة إلى المفضلة", "পছন্দের তালিকায় যোগ করুন", "Adicionar aos favoritos", "پسندیدہ میں شامل کریں"),
    "Повтор" to arrayOf("Повтор", "Repeat", "Повтор", "重复", "दोहराएँ", "Repetir", "Répéter", "تكرار", "পুনরাবৃত্তি", "Repetir", "دہرائیں"),
    "обложка по нажатию" to arrayOf("обложка по нажатию", "tap the cover to change", "натисни обкладинку, щоб змінити", "点击封面可更换", "कवर बदलने के लिए टैप करें", "toca la portada para cambiarla", "touchez la pochette pour la changer", "اضغط على الغلاف للتغيير", "কভারে ট্যাপ করে বদলান", "toque na capa para trocar", "کور پر ٹیپ کر کے بدلیں"),
    "В плейлисте пока нет треков" to arrayOf("В плейлисте пока нет треков", "No tracks in this playlist yet", "У плейлисті поки немає треків", "播放列表中还没有歌曲", "इस प्लेलिस्ट में अभी कोई ट्रैक नहीं है", "Aún no hay pistas en esta lista", "Aucun titre dans cette playlist pour le moment", "لا توجد مقاطع في قائمة التشغيل بعد", "এই প্লেলিস্টে এখনও কোনো ট্র্যাক নেই", "Nenhuma faixa nesta playlist ainda", "اس پلے لسٹ میں ابھی کوئی ٹریک نہیں"),
    "Треков не найдено. Разреши доступ к музыке в настройках приложения." to arrayOf("Треков не найдено. Разреши доступ к музыке в настройках приложения.", "No tracks found. Allow access to music in the app settings.", "Треків не знайдено. Дозволь доступ до музики в налаштуваннях застосунку.", "未找到歌曲。请在应用设置中允许访问音乐。", "कोई ट्रैक नहीं मिला। ऐप सेटिंग्स में संगीत तक पहुँच की अनुमति दें।", "No se encontraron pistas. Permite el acceso a la música en los ajustes de la app.", "Aucun titre trouvé. Autorisez l'accès à la musique dans les paramètres de l'application.", "لم يتم العثور على مقاطع. اسمح بالوصول إلى الموسيقى في إعدادات التطبيق.", "কোনো ট্র্যাক পাওয়া যায়নি। অ্যাপের সেটিংসে সংগীতের অ্যাক্সেস দিন।", "Nenhuma faixa encontrada. Permita o acesso à música nas configurações do app.", "کوئی ٹریک نہیں ملا۔ ایپ کی ترتیبات میں موسیقی تک رسائی کی اجازت دیں۔"),
    "Добавить треки" to arrayOf("Добавить треки", "Add tracks", "Додати треки", "添加歌曲", "ट्रैक जोड़ें", "Añadir pistas", "Ajouter des titres", "إضافة مقاطع", "ট্র্যাক যোগ করুন", "Adicionar faixas", "ٹریکس شامل کریں"),
    "Не удалось подготовить файл" to arrayOf("Не удалось подготовить файл", "Could not prepare the file", "Не вдалося підготувати файл", "无法准备文件", "फ़ाइल तैयार नहीं हो सकी", "No se pudo preparar el archivo", "Impossible de préparer le fichier", "تعذر تجهيز الملف", "ফাইল প্রস্তুত করা যায়নি", "Não foi possível preparar o arquivo", "فائل تیار نہیں ہو سکی"),
    "Настройки" to arrayOf("Настройки", "Settings", "Налаштування", "设置", "सेटिंग्स", "Ajustes", "Paramètres", "الإعدادات", "সেটিংস", "Configurações", "ترتیبات"),
    "Фон" to arrayOf("Фон", "Background", "Фон", "背景", "पृष्ठभूमि", "Fondo", "Arrière-plan", "الخلفية", "পটভূমি", "Plano de fundo", "پس منظر"),
    "Размер" to arrayOf("Размер", "Size", "Розмір", "大小", "आकार", "Tamaño", "Taille", "الحجم", "আকার", "Tamanho", "سائز"),
    "Верхний цвет" to arrayOf("Верхний цвет", "Top colour", "Верхній колір", "顶部颜色", "ऊपरी रंग", "Color superior", "Couleur du haut", "اللون العلوي", "উপরের রং", "Cor do topo", "اوپری رنگ"),
    "Нижний цвет" to arrayOf("Нижний цвет", "Bottom colour", "Нижній колір", "底部颜色", "निचला रंग", "Color inferior", "Couleur du bas", "اللون السفلي", "নিচের রং", "Cor da base", "نچلا رنگ"),
    "Фото как фон" to arrayOf("Фото как фон", "Photo as background", "Фото як фон", "照片作为背景", "फ़ोटो को पृष्ठभूमि बनाएँ", "Foto como fondo", "Photo en arrière-plan", "صورة كخلفية", "ছবি পটভূমি হিসেবে", "Foto como plano de fundo", "تصویر پس منظر کے طور پر"),
    "Убрать фото" to arrayOf("Убрать фото", "Remove photo", "Прибрати фото", "移除照片", "फ़ोटो हटाएँ", "Quitar foto", "Retirer la photo", "إزالة الصورة", "ছবি সরান", "Remover foto", "تصویر ہٹائیں"),
    "Световые пятна" to arrayOf("Световые пятна", "Light spots", "Світлові плями", "光斑", "प्रकाश धब्बे", "Manchas de luz", "Taches lumineuses", "بقع ضوئية", "আলোর বিন্দু", "Manchas de luz", "روشنی کے دھبے"),
    "Обложки треков в списках" to arrayOf("Обложки треков в списках", "Track covers in lists", "Обкладинки треків у списках", "列表中的歌曲封面", "सूची में ट्रैक कवर", "Portadas en las listas", "Pochettes dans les listes", "أغلفة المقاطع في القوائم", "তালিকায় ট্র্যাকের কভার", "Capas nas listas", "فہرست میں ٹریک کور"),
    "Обложка в плеере" to arrayOf("Обложка в плеере", "Cover in player", "Обкладинка в плеєрі", "播放器中的封面", "प्लेयर में कवर", "Portada en el reproductor", "Pochette dans le lecteur", "الغلاف في المشغل", "প্লেয়ারে কভার", "Capa no player", "پلیئر میں کور"),
    "Сбросить всё" to arrayOf("Сбросить всё", "Reset everything", "Скинути все", "全部重置", "सब कुछ रीसेट करें", "Restablecer todo", "Tout réinitialiser", "إعادة ضبط الكل", "সব রিসেট করুন", "Redefinir tudo", "سب کچھ ری سیٹ کریں"),
    "Любимые треки" to arrayOf("Любимые треки", "Favourite tracks", "Улюблені треки", "收藏的歌曲", "पसंदीदा ट्रैक", "Pistas favoritas", "Titres favoris", "المقاطع المفضلة", "পছন্দের ট্র্যাক", "Faixas favoritas", "پسندیدہ ٹریکس"),
    "Импорт" to arrayOf("Импорт", "Import", "Імпорт", "导入", "आयात", "Importado", "Importé", "مستورد", "আমদানি", "Importado", "درآمد شدہ"),
    "Плейлист добавлен" to arrayOf("Плейлист добавлен", "Playlist added", "Плейлист додано", "已添加播放列表", "प्लेलिस्ट जोड़ी गई", "Lista añadida", "Playlist ajoutée", "تمت إضافة قائمة التشغيل", "প্লেলিস্ট যোগ হয়েছে", "Playlist adicionada", "پلے لسٹ شامل کر دی گئی"),
    "Не удалось открыть файл плейлиста" to arrayOf("Не удалось открыть файл плейлиста", "Could not open the playlist file", "Не вдалося відкрити файл плейлиста", "无法打开播放列表文件", "प्लेलिस्ट फ़ाइल नहीं खुल सकी", "No se pudo abrir el archivo de la lista", "Impossible d'ouvrir le fichier de la playlist", "تعذر فتح ملف قائمة التشغيل", "প্লেলিস্ট ফাইল খোলা যায়নি", "Não foi possível abrir o arquivo da playlist", "پلے لسٹ کی فائل نہیں کھل سکی"),
    "Кастомизация" to arrayOf("Кастомизация", "Customization", "Кастомізація", "个性化", "कस्टमाइज़ेशन", "Personalización", "Personnalisation", "التخصيص", "কাস্টমাইজেশন", "Personalização", "حسب ضرورت ترتیب"),
    "Фон, размер, стекло" to arrayOf("Фон, размер, стекло", "Background, size, glass", "Фон, розмір, скло", "背景、大小、玻璃效果", "पृष्ठभूमि, आकार, ग्लास", "Fondo, tamaño, cristal", "Arrière-plan, taille, verre", "الخلفية والحجم والزجاج", "পটভূমি, আকার, গ্লাস", "Fundo, tamanho, vidro", "پس منظر، سائز، گلاس"),
    "Язык" to arrayOf("Язык", "Language", "Мова", "语言", "भाषा", "Idioma", "Langue", "اللغة", "ভাষা", "Idioma", "زبان"),
    "Выбери язык интерфейса" to arrayOf("Выбери язык интерфейса", "Choose the interface language", "Обери мову інтерфейсу", "选择界面语言", "इंटरफ़ेस की भाषा चुनें", "Elige el idioma de la interfaz", "Choisissez la langue de l'interface", "اختر لغة الواجهة", "ইন্টারফেসের ভাষা বেছে নিন", "Escolha o idioma da interface", "انٹرفیس کی زبان منتخب کریں"),
    "Конфиденциальность и автор" to arrayOf("Конфиденциальность и автор", "Privacy and author", "Конфіденційність і автор", "隐私与作者", "गोपनीयता और लेखक", "Privacidad y autor", "Confidentialité et auteur", "الخصوصية والمؤلف", "গোপনীয়তা ও লেখক", "Privacidade e autor", "رازداری اور مصنف"),
    "Данные и автор" to arrayOf("Данные и автор", "Data and author", "Дані та автор", "数据与作者", "डेटा और लेखक", "Datos y autor", "Données et auteur", "البيانات والمؤلف", "ডেটা ও লেখক", "Dados e autor", "ڈیٹا اور مصنف"),
    "Конфиденциальность" to arrayOf("Конфиденциальность", "Privacy", "Конфіденційність", "隐私", "गोपनीयता", "Privacidad", "Confidentialité", "الخصوصية", "গোপনীয়তা", "Privacidade", "رازداری"),
    "Автор" to arrayOf("Автор", "Author", "Автор", "作者", "लेखक", "Autor", "Auteur", "المؤلف", "লেখক", "Autor", "مصنف"),
    "Стекло" to arrayOf("Стекло", "Glass effect", "Скло", "玻璃效果", "ग्लास प्रभाव", "Efecto cristal", "Effet verre", "تأثير الزجاج", "গ্লাস ইফেক্ট", "Efeito vidro", "گلاس ایفیکٹ"),
    "Прозрачность" to arrayOf("Прозрачность", "Transparency", "Прозорість", "透明度", "पारदर्शिता", "Transparencia", "Transparence", "الشفافية", "স্বচ্ছতা", "Transparência", "شفافیت"),
    "Версия" to arrayOf("Версия", "Version", "Версія", "版本", "संस्करण", "Versión", "Version", "الإصدار", "সংস্করণ", "Versão", "ورژن"),
    "Стиль панелей" to arrayOf("Стиль панелей", "Panel style", "Стиль панелей", "面板样式", "पैनल शैली", "Estilo de paneles", "Style des panneaux", "نمط اللوحات", "প্যানেলের স্টাইল", "Estilo dos painéis", "پینلز کا انداز"),
    "Сплошные" to arrayOf("Сплошные", "Solid", "Суцільні", "实色", "ठोस", "Sólidos", "Opaques", "صلبة", "কঠিন", "Sólidos", "ٹھوس"),
    "Список" to arrayOf("Список", "List", "Список", "列表", "सूची", "Lista", "Liste", "قائمة", "তালিকা", "Lista", "فہرست"),
    "Плитки" to arrayOf("Плитки", "Tiles", "Плитки", "方块", "टाइल", "Mosaico", "Mosaïque", "بلاط", "টাইল", "Blocos", "ٹائلز"),
    "Плиток в ряд" to arrayOf("Плиток в ряд", "Tiles per row", "Плиток у ряду", "每行方块数", "प्रति पंक्ति टाइल", "Mosaicos por fila", "Mosaïques par ligne", "عدد البلاط في الصف", "প্রতি সারিতে টাইল", "Blocos por linha", "ہر قطار میں ٹائلز"),
    "Вид треков" to arrayOf("Вид треков", "Track view", "Вигляд треків", "歌曲视图", "ट्रैक दृश्य", "Vista de pistas", "Affichage des titres", "عرض المقاطع", "ট্র্যাক দেখার ধরন", "Exibição das faixas", "ٹریکس کا منظر"),
    "Эквалайзер" to arrayOf("Эквалайзер", "Equalizer", "Еквалайзер", "均衡器", "इक्वलाइज़र", "Ecualizador", "Égaliseur", "المعادل", "ইকুয়ালাইজার", "Equalizador", "ایکولائزر"),
    "Удалить трек" to arrayOf("Удалить трек", "Delete track", "Видалити трек", "删除歌曲", "ट्रैक हटाएँ", "Eliminar pista", "Supprimer le titre", "حذف المقطع", "ট্র্যাক মুছুন", "Excluir faixa", "ٹریک حذف کریں"),
    "Удалить трек с телефона?" to arrayOf("Удалить трек с телефона?", "Delete this track from the phone?", "Видалити трек з телефона?", "从手机上删除这首歌曲？", "फ़ोन से यह ट्रैक हटाएँ?", "¿Eliminar esta pista del teléfono?", "Supprimer ce titre du téléphone ?", "حذف هذا المقطع من الهاتف؟", "ফোন থেকে এই ট্র্যাক মুছবেন?", "Excluir esta faixa do celular?", "یہ ٹریک فون سے حذف کریں؟"),
    "Не удалось удалить файл" to arrayOf("Не удалось удалить файл", "Could not delete the file", "Не вдалося видалити файл", "无法删除文件", "फ़ाइल हटाई नहीं जा सकी", "No se pudo eliminar el archivo", "Impossible de supprimer le fichier", "تعذر حذف الملف", "ফাইল মুছতে পারা যায়নি", "Não foi possível excluir o arquivo", "فائل حذف نہیں ہو سکی"),
    "Цвет шрифта" to arrayOf("Цвет шрифта", "Font colour", "Колір шрифту", "字体颜色", "फ़ॉन्ट का रंग", "Color de texto", "Couleur du texte", "لون الخط", "ফন্টের রং", "Cor do texto", "فونٹ کا رنگ"),
    "Свой цвет" to arrayOf("Свой цвет", "Custom", "Свій колір", "自定义", "कस्टम", "Personalizado", "Personnalisé", "مخصص", "কাস্টম", "Personalizado", "حسبِ پسند"),
    "Выбор цвета" to arrayOf("Выбор цвета", "Pick a colour", "Вибір кольору", "选择颜色", "रंग चुनें", "Elegir color", "Choisir une couleur", "اختيار اللون", "রং বাছুন", "Escolher cor", "رنگ منتخب کریں"),
    "Яркость" to arrayOf("Яркость", "Brightness", "Яскравість", "亮度", "चमक", "Brillo", "Luminosité", "السطوع", "উজ্জ্বলতা", "Brilho", "چمک"),
    "Размер текста" to arrayOf("Размер текста", "Text size", "Розмір тексту", "文字大小", "टेक्स्ट का आकार", "Tamaño del texto", "Taille du texte", "حجم النص", "লেখার আকার", "Tamanho do texto", "متن کا سائز"),
    "Пример текста" to arrayOf("Пример текста", "Sample text", "Приклад тексту", "示例文字", "नमूना टेक्स्ट", "Texto de ejemplo", "Exemple de texte", "نص تجريبي", "নমুনা লেখা", "Texto de exemplo", "نمونہ متن"),
    "Вид плеера" to arrayOf("Вид плеера", "Player style", "Вигляд плеєра", "播放器样式", "प्लेयर शैली", "Estilo del reproductor", "Style du lecteur", "نمط المشغل", "প্লেয়ারের ধরন", "Estilo do player", "پلیئر کا انداز"),
    "Обычный" to arrayOf("Обычный", "Classic", "Звичайний", "经典", "सामान्य", "Clásico", "Classique", "عادي", "সাধারণ", "Clássico", "عام"),
    "Диск" to arrayOf("Диск", "Disc", "Диск", "唱片", "डिस्क", "Disco", "Disque", "قرص", "ডিস্ক", "Disco", "ڈسک"),
    "Найти по названию" to arrayOf("Найти по названию", "Search by name", "Знайти за назвою", "按名称搜索", "नाम से खोजें", "Buscar por nombre", "Chercher par nom", "البحث بالاسم", "নাম দিয়ে খুঁজুন", "Buscar pelo nome", "نام سے تلاش کریں"),
    "Исполнитель" to arrayOf("Исполнитель", "Artist", "Виконавець", "歌手", "कलाकार", "Artista", "Artiste", "الفنان", "শিল্পী", "Artista", "فنکار"),
    "Найти" to arrayOf("Найти", "Search", "Знайти", "搜索", "खोजें", "Buscar", "Chercher", "بحث", "খুঁজুন", "Buscar", "تلاش کریں"),
    "Найти другой" to arrayOf("Найти другой", "Find another", "Знайти інший", "换一个", "दूसरा खोजें", "Buscar otra", "En chercher d'autres", "البحث عن غيرها", "অন্যটি খুঁজুন", "Buscar outra", "دوسرا تلاش کریں"),
    "Ничего не найдено" to arrayOf("Ничего не найдено", "Nothing found", "Нічого не знайдено", "未找到任何内容", "कुछ नहीं मिला", "No se encontró nada", "Aucun résultat", "لم يتم العثور على شيء", "কিছু পাওয়া যায়নি", "Nada encontrado", "کچھ نہیں ملا"),
    "Белый" to arrayOf("Белый", "White", "Білий", "白色", "सफ़ेद", "Blanco", "Blanc", "أبيض", "সাদা", "Branco", "سفید"),
    "Розовый" to arrayOf("Розовый", "Pink", "Рожевий", "粉色", "गुलाबी", "Rosa", "Rose", "وردي", "গোলাপী", "Rosa", "گلابی"),
    "Эквалайзер недоступен на этом телефоне" to arrayOf("Эквалайзер недоступен на этом телефоне", "The equalizer is not available on this phone", "Еквалайзер недоступний на цьому телефоні", "此手机不支持均衡器", "इस फ़ोन पर इक्वलाइज़र उपलब्ध नहीं है", "El ecualizador no está disponible en este teléfono", "L'égaliseur n'est pas disponible sur ce téléphone", "المعادل غير متوفر على هذا الهاتف", "এই ফোনে ইকুয়ালাইজার পাওয়া যায় না", "O equalizador não está disponível neste celular", "اس فون پر ایکولائزر دستیاب نہیں"),
    "Трек" to arrayOf("Трек", "Track", "Трек", "歌曲", "ट्रैक", "Pista", "Titre", "المقطع", "ট্র্যাক", "Faixa", "ٹریک"),
    "Текст" to arrayOf("Текст", "Lyrics", "Текст", "歌词", "गीत", "Letra", "Paroles", "الكلمات", "গানের কথা", "Letra", "بول"),
    "Текст недоступен" to arrayOf("Текст недоступен", "Lyrics not available", "Текст недоступний", "歌词不可用", "गीत उपलब्ध नहीं है", "Letra no disponible", "Paroles indisponibles", "الكلمات غير متوفرة", "গানের কথা পাওয়া যায়নি", "Letra indisponível", "بول دستیاب نہیں"),
    "Вставить текст вручную" to arrayOf("Вставить текст вручную", "Enter lyrics manually", "Вставити текст вручну", "手动输入歌词", "गीत हाथ से डालें", "Introducir letra manualmente", "Saisir les paroles manuellement", "إدخال الكلمات يدويا", "হাতে গানের কথা লিখুন", "Inserir letra manualmente", "بول دستی درج کریں"),
    "Искать текст в интернете" to arrayOf("Искать текст в интернете", "Search for lyrics online", "Шукати текст в інтернеті", "在网上搜索歌词", "इंटरनेट पर गीत खोजें", "Buscar letra en internet", "Chercher les paroles sur Internet", "البحث عن الكلمات على الإنترنت", "ইন্টারনেটে গানের কথা খুঁজুন", "Buscar letra na internet", "انٹرنیٹ پر بول تلاش کریں"),
    "Загрузка текста..." to arrayOf("Загрузка текста...", "Loading lyrics...", "Завантаження тексту...", "正在加载歌词...", "गीत लोड हो रहा है...", "Cargando letra...", "Chargement des paroles...", "جارٍ تحميل الكلمات...", "গানের কথা লোড হচ্ছে...", "Carregando letra...", "بول لوڈ ہو رہے ہیں..."),
    "Источник" to arrayOf("Источник", "Source", "Джерело", "来源", "स्रोत", "Fuente", "Source", "المصدر", "উৎস", "Fonte", "ماخذ"),
    "Вручную" to arrayOf("Вручную", "Manual", "Вручну", "手动", "मैन्युअल", "Manual", "Manuel", "يدوي", "ম্যানুয়াল", "Manual", "دستی"),
    "Громкость плеера" to arrayOf("Громкость плеера", "Player volume", "Гучність плеєра", "播放器音量", "प्लेयर की आवाज़", "Volumen del reproductor", "Volume du lecteur", "مستوى صوت المشغل", "প্লেয়ারের ভলিউম", "Volume do player", "پلیئر کا والیوم"),
    "Меню плеера" to arrayOf("Меню плеера", "Player menu", "Меню плеєра", "播放器菜单", "प्लेयर मेनू", "Menú del reproductor", "Menu du lecteur", "قائمة المشغل", "প্লেয়ারের মেনু", "Menu do player", "پلیئر مینو"),
    "Сохранить" to arrayOf("Сохранить", "Save", "Зберегти", "保存", "सहेजें", "Guardar", "Enregistrer", "حفظ", "সংরক্ষণ", "Salvar", "محفوظ کریں"),
)
