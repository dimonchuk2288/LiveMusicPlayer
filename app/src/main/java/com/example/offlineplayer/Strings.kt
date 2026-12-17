package com.example.offlineplayer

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

/** Translates a Russian text into the current language. Falls back to the Russian text. */
fun tr(key: String): String {
    val row = STRINGS[key] ?: return key
    val index = LANGUAGES.indexOfFirst { it.first == I18n.lang }.coerceAtLeast(0)
    return row.getOrNull(index)?.takeIf { it.isNotEmpty() } ?: key
}

private val STRINGS: Map<String, Array<String>> = mapOf(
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
    "Маленькие" to arrayOf("Маленькие", "Small", "Малі", "小", "छोटे", "Pequeñas", "Petites", "صغيرة", "ছোট", "Pequenas", "چھوٹے"),
    "Средние" to arrayOf("Средние", "Medium", "Середні", "中", "मध्यम", "Medianas", "Moyennes", "متوسطة", "মাঝারি", "Médias", "درمیانے"),
    "Большие" to arrayOf("Большие", "Large", "Великі", "大", "बड़े", "Grandes", "Grandes", "كبيرة", "বড়", "Grandes", "بڑے"),
    "Обложка в плеере" to arrayOf("Обложка в плеере", "Cover in player", "Обкладинка в плеєрі", "播放器中的封面", "प्लेयर में कवर", "Portada en el reproductor", "Pochette dans le lecteur", "الغلاف في المشغل", "প্লেয়ারে কভার", "Capa no player", "پلیئر میں کور"),
    "Маленькая" to arrayOf("Маленькая", "Small", "Мала", "小", "छोटा", "Pequeña", "Petite", "صغير", "ছোট", "Pequena", "چھوٹا"),
    "Средняя" to arrayOf("Средняя", "Medium", "Середня", "中", "मध्यम", "Mediana", "Moyenne", "متوسط", "মাঝারি", "Média", "درمیانہ"),
    "Большая" to arrayOf("Большая", "Large", "Велика", "大", "बड़ा", "Grande", "Grande", "كبير", "বড়", "Grande", "بڑا"),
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
    "Приложение работает полностью офлайн. Оно не отправляет данные в интернет и не собирает статистику. Музыка, плейлисты и настройки хранятся только на этом телефоне." to arrayOf("Приложение работает полностью офлайн. Оно не отправляет данные в интернет и не собирает статистику. Музыка, плейлисты и настройки хранятся только на этом телефоне.", "The app works fully offline. It does not send data to the internet and does not collect statistics. Music, playlists and settings are stored only on this phone.", "Застосунок працює повністю офлайн. Він не надсилає дані в інтернет і не збирає статистику. Музика, плейлисти та налаштування зберігаються лише на цьому телефоні.", "本应用完全离线运行。它不会向互联网发送数据，也不收集统计信息。音乐、播放列表和设置只保存在这部手机上。", "यह ऐप पूरी तरह ऑफ़लाइन काम करता है। यह इंटरनेट पर कोई डेटा नहीं भेजता और आँकड़े एकत्र नहीं करता। संगीत, प्लेलिस्ट और सेटिंग्स केवल इसी फ़ोन में सहेजी जाती हैं।", "La app funciona completamente sin conexión. No envía datos a internet ni recopila estadísticas. La música, las listas y los ajustes se guardan solo en este teléfono.", "L'application fonctionne entièrement hors ligne. Elle n'envoie aucune donnée sur Internet et ne collecte aucune statistique. La musique, les playlists et les paramètres ne sont stockés que sur ce téléphone.", "يعمل التطبيق بالكامل دون اتصال. لا يرسل أي بيانات إلى الإنترنت ولا يجمع إحصاءات. تُحفظ الموسيقى وقوائم التشغيل والإعدادات على هذا الهاتف فقط.", "এই অ্যাপটি সম্পূর্ণ অফলাইনে কাজ করে। এটি ইন্টারনেটে কোনো ডেটা পাঠায় না এবং পরিসংখ্যান সংগ্রহ করে না। সংগীত, প্লেলিস্ট ও সেটিংস শুধু এই ফোনে সংরক্ষিত থাকে।", "O app funciona totalmente offline. Ele não envia dados para a internet e não coleta estatísticas. Música, playlists e configurações ficam guardadas apenas neste celular.", "یہ ایپ مکمل طور پر آف لائن کام کرتی ہے۔ یہ انٹرنیٹ پر کوئی ڈیٹا نہیں بھیجتی اور اعداد و شمار جمع نہیں کرتی۔ موسیقی، پلے لسٹس اور ترتیبات صرف اسی فون میں محفوظ رہتی ہیں۔"),
    "Стекло" to arrayOf("Стекло", "Glass effect", "Скло", "玻璃效果", "ग्लास प्रभाव", "Efecto cristal", "Effet verre", "تأثير الزجاج", "গ্লাস ইফেক্ট", "Efeito vidro", "گلاس ایفیکٹ"),
    "Прозрачность" to arrayOf("Прозрачность", "Transparency", "Прозорість", "透明度", "पारदर्शिता", "Transparencia", "Transparence", "الشفافية", "স্বচ্ছতা", "Transparência", "شفافیت"),
    "Версия" to arrayOf("Версия", "Version", "Версія", "版本", "संस्करण", "Versión", "Version", "الإصدار", "সংস্করণ", "Versão", "ورژن"),
    "Стиль панелей" to arrayOf("Стиль панелей", "Panel style", "Стиль панелей", "面板样式", "पैनल शैली", "Estilo de paneles", "Style des panneaux", "نمط اللوحات", "প্যানেলের স্টাইল", "Estilo dos painéis", "پینلز کا انداز"),
    "Сплошные" to arrayOf("Сплошные", "Solid", "Суцільні", "实色", "ठोस", "Sólidos", "Opaques", "صلبة", "কঠিন", "Sólidos", "ٹھوس"),
    "Список" to arrayOf("Список", "List", "Список", "列表", "सूची", "Lista", "Liste", "قائمة", "তালিকা", "Lista", "فہرست"),
    "Плитки" to arrayOf("Плитки", "Tiles", "Плитки", "方块", "टाइल", "Mosaico", "Mosaïque", "بلاط", "টাইল", "Blocos", "ٹائلز"),
    "Плиток в ряд" to arrayOf("Плиток в ряд", "Tiles per row", "Плиток у ряду", "每行方块数", "प्रति पंक्ति टाइल", "Mosaicos por fila", "Mosaïques par ligne", "عدد البلاط في الصف", "প্রতি সারিতে টাইল", "Blocos por linha", "ہر قطار میں ٹائلز"),
    "Вид треков" to arrayOf("Вид треков", "Track view", "Вигляд треків", "歌曲视图", "ट्रैक दृश्य", "Vista de pistas", "Affichage des titres", "عرض المقاطع", "ট্র্যাক দেখার ধরন", "Exibição das faixas", "ٹریکس کا منظر"),
    "Радиус искривления" to arrayOf("Радиус искривления", "Curvature radius", "Радіус викривлення", "弯曲半径", "वक्रता त्रिज्या", "Radio de curvatura", "Rayon de courbure", "نصف قطر الانحناء", "বাঁকের ব্যাসার্ধ", "Raio de curvatura", "خم کا رداس"),
    "Эквалайзер" to arrayOf("Эквалайзер", "Equalizer", "Еквалайзер", "均衡器", "इक्वलाइज़र", "Ecualizador", "Égaliseur", "المعادل", "ইকুয়ালাইজার", "Equalizador", "ایکولائزر"),
    "Удалить трек" to arrayOf("Удалить трек", "Delete track", "Видалити трек", "删除歌曲", "ट्रैक हटाएँ", "Eliminar pista", "Supprimer le titre", "حذف المقطع", "ট্র্যাক মুছুন", "Excluir faixa", "ٹریک حذف کریں"),
    "Удалить трек с телефона?" to arrayOf("Удалить трек с телефона?", "Delete this track from the phone?", "Видалити трек з телефона?", "从手机上删除这首歌曲？", "फ़ोन से यह ट्रैक हटाएँ?", "¿Eliminar esta pista del teléfono?", "Supprimer ce titre du téléphone ?", "حذف هذا المقطع من الهاتف؟", "ফোন থেকে এই ট্র্যাক মুছবেন?", "Excluir esta faixa do celular?", "یہ ٹریک فون سے حذف کریں؟"),
    "Не удалось удалить файл" to arrayOf("Не удалось удалить файл", "Could not delete the file", "Не вдалося видалити файл", "无法删除文件", "फ़ाइल हटाई नहीं जा सकी", "No se pudo eliminar el archivo", "Impossible de supprimer le fichier", "تعذر حذف الملف", "ফাইল মুছতে পারা যায়নি", "Não foi possível excluir o arquivo", "فائل حذف نہیں ہو سکی"),
    "Цвет шрифта" to arrayOf("Цвет шрифта", "Font colour", "Колір шрифту", "字体颜色", "फ़ॉन्ट का रंग", "Color de texto", "Couleur du texte", "لون الخط", "ফন্টের রং", "Cor do texto", "فونٹ کا رنگ"),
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
