package ru.nickzhirnoff2.bulbapp.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable

/**
 * Every user-visible string of the app, resolved per the in-app language.
 * Composables read it through [bulbStrings]; parameterized texts are lambdas.
 */
data class Strings(
    // Login.
    val typingPhrases: List<String>,
    val continueWithEmail: String,

    // Auth flow.
    val authEmailTitle: String,
    val authEmailSubtitle: String,
    val emailPlaceholder: String,
    val continueButton: String,
    val haveAccountPrompt: String,
    val logInLink: String,
    val welcomeBackTitle: String,
    val welcomeBackSubtitle: String,
    val emailField: String,
    val passwordField: String,
    val logInButton: String,
    val checkEmailTitle: String,
    val otpSentPrefix: String,
    val sendNewCodeIn: (Int) -> String,
    val didntGetCode: String,
    val sendAgainLink: String,
    val createPasswordTitle: String,
    val createPasswordSubtitle: String,
    val repeatPasswordField: String,
    val reqMinLength: String,
    val reqPasswordsMatch: String,
    val reqLatinOnly: String,
    val reqNicknameLength: String,
    val nicknameTitle: String,
    val nicknameSubtitle: String,
    val nicknamePlaceholder: String,
    val letsPlayButton: String,
    val showPassword: String,
    val hidePassword: String,
    val back: String,
    val close: String,
    val somethingWentWrong: String,

    // Main screen.
    val catTruthOrDare: String,
    val catTests: String,
    val catCodeNames: String,
    val catConfess: String,
    val heroVillainTitle: String,
    val heroAiTitle: String,
    val communityPacks: String,
    val cardsCount: (Int) -> String,
    val comingSoonTitle: String,
    val comingSoonMessage: (String) -> String,
    val gotIt: String,
    val playPackTitle: (String) -> String,
    val packInfoMessage: (Int, Int, String) -> String,
    val spin: String,
    val touch: String,
    val play: String,

    // Community packs (offline mock content).
    val packIcebreaker: String,
    val packIcebreakerTruths: List<String>,
    val packIcebreakerDares: List<String>,
    val packMovie: String,
    val packMovieTruths: List<String>,
    val packMovieDares: List<String>,
    val packDeep: String,
    val packDeepTruths: List<String>,
    val packDeepDares: List<String>,
    val packSpicy: String,
    val packSpicyTruths: List<String>,
    val packSpicyDares: List<String>,

    // Mock card texts (offline decks).
    val mockCardDareDance: String,
    val mockCardTruthVersion: String,
    val mockCardTruthCall: String,
    val mockCardDareQuestions: String,
    val mockCardDareRecreatePhoto: String,
    val mockCardDareCopyPose: String,

    // Choose mode.
    val chooseMode: String,
    val start: String,
    val safe: String,
    val wild: String,
    val truth: String,
    val dare: String,
    val exampleTruthText: String,
    val exampleDareText: String,
    val noCardsError: String,
    val cantStartTitle: String,

    // Games.
    val exit: String,
    val truthChip: String,
    val dareChip: String,
    val backButton: String,
    val nextButton: String,
    val finishButton: String,
    val showPhoto: String,
    val bottle: String,

    // Tests.
    val testQuestions: List<String>,
    val testHeading: String,
    val scaleLabels: List<String>,
    val verdictAgainst: String,
    val verdictNeutral: String,
    val verdictSupportive: String,
    val verdictVerySupportive: String,
    val sectionOverall: String,
    val sectionScales: String,
    val sectionAnalysis: String,
    val analysisText: String,
    val startAgain: String,
    val progress: (Int, Int) -> String,

    // My cards.
    val cardsHeader: (Int) -> String,
    val tryAgain: String,
    val noCardsYet: String,
    val noCardsHint: String,
    val onReview: String,
    val badgeSafe: String,
    val badgeWild: String,
    val deleteCardTitle: String,
    val deleteCardMessage: String,
    val delete: String,
    val cancel: String,
    val newCardTitle: String,
    val truthPlaceholder: String,
    val darePlaceholder: String,
    val addImage: String,
    val removePhoto: String,
    val moderationNote: String,
    val save: String,
    val publishErrorTitle: String,

    // Profile.
    val profile: String,
    val change: String,
    val logOut: String,
    val name: String,
    val email: String,
    val resetPassword: String,
    val myCards: String,
    val language: String,
    val resetUnavailable: String,
    val changeNickname: String,
    val changeEmail: String,
    val nicknameHint: String,
    val emailChangeHint: String,
    val doesntMatchYet: String,
    val saveAction: String,
    val cancelAction: String,
    val systemLanguage: String,

    // Backend error texts.
    val errNetwork: String,
    val errUnauthorized: String,
    val errDecoding: String,
    val errEmailTaken: String,
    val errUsernameTaken: String,
    val errInvalidCredentials: String,
    val errEmailNotVerified: String,
    val errInvalidCode: String,
    val errTooManyAttempts: String,
    val errSendLimit: String,
    val errInvalidSetupToken: String,
    val errMailDelivery: String,
    val errImageTooLarge: String,
    val errUnsupportedMedia: String,
    val errCardNotFound: String,
    val errSessionNotFound: String,
    val errBadRequest: String,
    val errForbidden: String,
    val errNotFound: String,
    val errAlreadyExists: String,
    val errFileTooLarge: String,
    val errRateLimited: String,
    val errServer: String,
    val errRequestFailed: (Int) -> String,
)

/** Russian plural: 1/2–4/5+ forms, e.g. карточка/карточки/карточек. */
private fun ruPlural(n: Int, one: String, few: String, many: String): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1 && mod100 != 11 -> one
        mod10 in 2..4 && mod100 !in 12..14 -> few
        else -> many
    }
}

val enStrings = Strings(
    typingPhrases = listOf(
        "break the ice",
        "when was last time u cried?",
        "what makes you happy?",
        "tell me a secret",
    ),
    continueWithEmail = "Continue with Email",

    authEmailTitle = "What's your e-mail?",
    authEmailSubtitle = "We'll send a 6-digit code to confirm it's you.",
    emailPlaceholder = "you@example.com",
    continueButton = "Continue",
    haveAccountPrompt = "Already have an account?",
    logInLink = "Log in",
    welcomeBackTitle = "Welcome back",
    welcomeBackSubtitle = "Log in to keep playing.",
    emailField = "E-mail",
    passwordField = "Password",
    logInButton = "Log in",
    checkEmailTitle = "Check your e-mail",
    otpSentPrefix = "Enter the 6-digit code we sent to ",
    sendNewCodeIn = { seconds -> "Send a new code in 0:%02d".format(seconds) },
    didntGetCode = "Didn't get a code?",
    sendAgainLink = "Send again",
    createPasswordTitle = "Create a password",
    createPasswordSubtitle = "You'll use it to log in next time.",
    repeatPasswordField = "Repeat password",
    reqMinLength = "At least 8 characters",
    reqPasswordsMatch = "Passwords match",
    reqLatinOnly = "Only latin letters and digits",
    reqNicknameLength = "3–32 characters",
    nicknameTitle = "Pick a nickname",
    nicknameSubtitle = "This is how other players will see you.",
    nicknamePlaceholder = "nickname",
    letsPlayButton = "Let's play",
    showPassword = "Show password",
    hidePassword = "Hide password",
    back = "Back",
    close = "Close",
    somethingWentWrong = "Something went wrong. Please try again.",

    catTruthOrDare = "Truth or Dare",
    catTests = "Tests",
    catCodeNames = "CodeNames",
    catConfess = "Confess",
    heroVillainTitle = "What's your\nvillain era rating?",
    heroAiTitle = "What is the likelihood that you will be replaced by AI?",
    communityPacks = "Community packs",
    cardsCount = { n -> "$n cards" },
    comingSoonTitle = "Coming soon",
    comingSoonMessage = { name -> "$name will be available in upcoming updates. Stay tuned!" },
    gotIt = "Got it",
    playPackTitle = { title -> "Play \"$title\"" },
    packInfoMessage = { truths, dares, author ->
        val t = if (truths == 1) "truth" else "truths"
        val d = if (dares == 1) "dare" else "dares"
        "$truths $t and $dares $d from $author. Pick how to play:"
    },
    spin = "Spin",
    touch = "Touch",
    play = "Play",

    packIcebreaker = "Icebreaker",
    packIcebreakerTruths = listOf(
        "What's a version of yourself you quietly gave up on?",
        "Who in this room would you call at 3 a.m. and why?",
        "What was the best compliment you ever received?",
    ),
    packIcebreakerDares = listOf(
        "Talk only in questions for 30 seconds",
        "Recreate the profile photo of the person to your left",
    ),
    packMovie = "Movie night",
    packMovieTruths = listOf(
        "Which character would you betray the group for?",
        "What movie ending would you rewrite?",
    ),
    packMovieDares = listOf(
        "Impersonate a famous actor until someone names them",
        "Give an Oscar speech for the snack you're holding",
    ),
    packDeep = "Deep talks",
    packDeepTruths = listOf(
        "Do you actually miss that person or are you relieved they're gone?",
        "What advice would you give yourself five years ago?",
        "When did you last change your mind about something big?",
    ),
    packDeepDares = listOf(
        "Share the last voice message you sent",
    ),
    packSpicy = "Spicy",
    packSpicyTruths = listOf(
        "What's the boldest message you've ever sent?",
    ),
    packSpicyDares = listOf(
        "Whisper something to the person on your right",
        "Hold eye contact for a full minute",
    ),

    mockCardDareDance = "Dance like trump 30 seconds",
    mockCardTruthVersion = "What's a version of yourself you quietly gave up on, " +
        "and do you actually miss that person or are you relieved they're gone?",
    mockCardTruthCall = "Who in this room would you call at 3 a.m. and why?",
    mockCardDareQuestions = "Talk only in questions for 30 seconds",
    mockCardDareRecreatePhoto = "Recreate this photo with the person to your left",
    mockCardDareCopyPose = "Copy this pose and hold it until your next turn",

    chooseMode = "Choose mode",
    start = "start",
    safe = "Safe",
    wild = "Wild",
    truth = "Truth",
    dare = "Dare",
    exampleTruthText = "Why are pyramids that shape — is it to stop homeless people sleeping on them?",
    exampleDareText = "Dance the Trump dance without music for 30 seconds " +
        "and then imitate his manner of speaking in the next round.",
    noCardsError = "There are no cards for these settings yet. " +
        "Try other ones or add your own in Profile → My cards.",
    cantStartTitle = "Can't start the game",

    exit = "Exit",
    truthChip = "truth",
    dareChip = "dare",
    backButton = "back",
    nextButton = "next",
    finishButton = "finish",
    showPhoto = "Show photo",
    bottle = "Bottle",

    testQuestions = listOf(
        "Women should engage in lesbian relationships to counter patriarchy",
        "Money is more important than love",
        "Jealousy is a sign of true feelings",
        "Friendship between a man and a woman is impossible",
        "Bitter truth is better than sweet lies",
    ),
    testHeading = "How supportive are you of feminist ideas?",
    scaleLabels = listOf("conservatism", "left", "radical", "cultural", "justice"),
    verdictAgainst = "against",
    verdictNeutral = "neutral",
    verdictSupportive = "supportive",
    verdictVerySupportive = "very supportive",
    sectionOverall = "Overall score",
    sectionScales = "Profile by scale",
    sectionAnalysis = "Detailed analysis",
    analysisText = "Conservatives, or non-feminists, generally uphold traditional gender roles and are " +
        "skeptical of feminist activism, while liberals support equality through reform, and " +
        "radical feminists call for restructuring the system itself. Cultural feminists " +
        "emphasize traditionally feminine values, and justice-focused supporters concentrate " +
        "on legal and economic equity.",
    startAgain = "start again",
    progress = { current, total -> "$current/$total" },

    cardsHeader = { n -> "Cards $n" },
    tryAgain = "Try again",
    noCardsYet = "No cards yet",
    noCardsHint = "Write your own truth or dare. After moderation it will show up in other players' games.",
    onReview = "On review",
    badgeSafe = "Safe",
    badgeWild = "Wild",
    deleteCardTitle = "Delete this card?",
    deleteCardMessage = "It will disappear from games for everyone.",
    delete = "Delete",
    cancel = "Cancel",
    newCardTitle = "New Truth or Dare",
    truthPlaceholder = "Ask something honest…",
    darePlaceholder = "Dare them to…",
    addImage = "Add image",
    removePhoto = "Remove photo",
    moderationNote = "Cards are checked by moderators before they show up in other players' games.",
    save = "save",
    publishErrorTitle = "Couldn't publish the card",

    profile = "Profile",
    change = "change",
    logOut = "Log out",
    name = "Name",
    email = "Email",
    resetPassword = "Reset password",
    myCards = "My cards",
    language = "Language",
    resetUnavailable = "Password reset isn't available yet. It's coming in one of the next updates.",
    changeNickname = "Change nickname",
    changeEmail = "Change e-mail",
    nicknameHint = "3–32 characters, latin letters and digits",
    emailChangeHint = "We'll send a 6-digit code here to confirm the new address",
    doesntMatchYet = "Doesn't match the requirements yet",
    saveAction = "Save",
    cancelAction = "Cancel",
    systemLanguage = "System",

    errNetwork = "Check your internet connection and try again",
    errUnauthorized = "Session expired, please log in again",
    errDecoding = "Failed to decode response",
    errEmailTaken = "An account with this e-mail already exists. Log in instead.",
    errUsernameTaken = "This nickname is already taken",
    errInvalidCredentials = "Invalid e-mail or password",
    errEmailNotVerified = "Confirm your e-mail before logging in",
    errInvalidCode = "Wrong code, try again",
    errTooManyAttempts = "Too many attempts. Request a new code.",
    errSendLimit = "Too many codes sent. Try again in an hour.",
    errInvalidSetupToken = "The sign-up session has expired. Start again.",
    errMailDelivery = "Couldn't send the e-mail. Try again later.",
    errImageTooLarge = "The image is too large (max 5 MB)",
    errUnsupportedMedia = "Only JPEG, PNG and WebP images are supported",
    errCardNotFound = "Card not found",
    errSessionNotFound = "The game has expired. Start a new one.",
    errBadRequest = "Invalid request",
    errForbidden = "You can't do that",
    errNotFound = "Not found",
    errAlreadyExists = "Already exists",
    errFileTooLarge = "The file is too large",
    errRateLimited = "Too many attempts, try again later",
    errServer = "Server error, try again later",
    errRequestFailed = { status -> "Request failed ($status)" },
)

val ruStrings = Strings(
    typingPhrases = listOf(
        "разрядить обстановку",
        "когда ты последний раз плакал(а)?",
        "что делает тебя счастливым?",
        "расскажи мне секрет",
    ),
    continueWithEmail = "Продолжить по e-mail",

    authEmailTitle = "Какой у тебя e-mail?",
    authEmailSubtitle = "Мы отправим 6-значный код, чтобы подтвердить, что это ты.",
    emailPlaceholder = "you@example.com",
    continueButton = "Продолжить",
    haveAccountPrompt = "Уже есть аккаунт?",
    logInLink = "Войти",
    welcomeBackTitle = "С возвращением",
    welcomeBackSubtitle = "Войди, чтобы продолжить игру.",
    emailField = "E-mail",
    passwordField = "Пароль",
    logInButton = "Войти",
    checkEmailTitle = "Проверь почту",
    otpSentPrefix = "Введи 6-значный код, который мы отправили на ",
    sendNewCodeIn = { seconds -> "Новый код можно запросить через 0:%02d".format(seconds) },
    didntGetCode = "Не пришёл код?",
    sendAgainLink = "Отправить ещё раз",
    createPasswordTitle = "Придумай пароль",
    createPasswordSubtitle = "Он понадобится для следующего входа.",
    repeatPasswordField = "Повтори пароль",
    reqMinLength = "Минимум 8 символов",
    reqPasswordsMatch = "Пароли совпадают",
    reqLatinOnly = "Только латинские буквы и цифры",
    reqNicknameLength = "От 3 до 32 символов",
    nicknameTitle = "Придумай никнейм",
    nicknameSubtitle = "Так тебя увидят другие игроки.",
    nicknamePlaceholder = "никнейм",
    letsPlayButton = "Начнём!",
    showPassword = "Показать пароль",
    hidePassword = "Скрыть пароль",
    back = "Назад",
    close = "Закрыть",
    somethingWentWrong = "Что-то пошло не так. Попробуй ещё раз.",

    catTruthOrDare = "Правда или действие",
    catTests = "Тесты",
    catCodeNames = "CodeNames",
    catConfess = "Confess",
    heroVillainTitle = "Какой у тебя\nрейтинг злодея?",
    heroAiTitle = "Какова вероятность, что тебя заменит ИИ?",
    communityPacks = "Паки сообщества",
    cardsCount = { n ->
        val noun = ruPlural(n, "карточка", "карточки", "карточек")
        "$n $noun"
    },
    comingSoonTitle = "Скоро появится",
    comingSoonMessage = { name -> "«$name» появится в следующих обновлениях. Оставайся с нами!" },
    gotIt = "Понятно",
    playPackTitle = { title -> "Играем в «$title»" },
    packInfoMessage = { truths, dares, author ->
        val t = ruPlural(truths, "правда", "правды", "правд")
        val d = ruPlural(dares, "действие", "действия", "действий")
        "$truths $t и $dares $d от $author. Выбери, как играть:"
    },
    spin = "Бутылка",
    touch = "Касания",
    play = "Играть",

    packIcebreaker = "Разогрев",
    packIcebreakerTruths = listOf(
        "Какую версию себя ты тихо оставил в прошлом?",
        "Кому из присутствующих ты бы позвонил в 3 часа ночи и почему?",
        "Какой комплимент ты запомнил больше всего?",
    ),
    packIcebreakerDares = listOf(
        "30 секунд говори только вопросами",
        "Повтори фото профиля человека слева от тебя",
    ),
    packMovie = "Киновечер",
    packMovieTruths = listOf(
        "За какого персонажа ты предал бы компанию?",
        "Какой финал фильма ты бы переписал?",
    ),
    packMovieDares = listOf(
        "Изображай известного актёра, пока кто-нибудь не угадает",
        "Произнеси оскаровскую речь от лица закуски в твоей руке",
    ),
    packDeep = "Серьёзные разговоры",
    packDeepTruths = listOf(
        "Ты правда скучаешь по этому человеку или вздохнул с облегчением, когда он ушёл?",
        "Какой совет ты дал бы себе пять лет назад?",
        "Когда ты в последний раз менял мнение о чём-то важном?",
    ),
    packDeepDares = listOf(
        "Покажи последнее голосовое, которое отправлял",
    ),
    packSpicy = "Остренькое",
    packSpicyTruths = listOf(
        "Какое самое смелое сообщение ты отправлял?",
    ),
    packSpicyDares = listOf(
        "Шепни что-нибудь человеку справа от тебя",
        "Смотри в глаза друг другу одну минуту",
    ),

    mockCardDareDance = "Танцуй как Трамп 30 секунд",
    mockCardTruthVersion = "Какую версию себя ты тихо оставил в прошлом — " +
        "и ты скучаешь по тому человеку или вздохнул с облегчением, что он ушёл?",
    mockCardTruthCall = "Кому из присутствующих ты бы позвонил в 3 часа ночи и почему?",
    mockCardDareQuestions = "30 секунд говори только вопросами",
    mockCardDareRecreatePhoto = "Повтори это фото с человеком слева от тебя",
    mockCardDareCopyPose = "Скопируй эту позу и держи её до своего следующего хода",

    chooseMode = "Выбери режим",
    start = "начать",
    safe = "Безопасный",
    wild = "Дерзкий",
    truth = "Правда",
    dare = "Действие",
    exampleTruthText = "Почему пирамиды такой формы — это чтобы бездомные на них не спали?",
    exampleDareText = "Танцуй танец Трампа без музыки 30 секунд, " +
        "а потом показывай его манеру речи в следующем раунде.",
    noCardsError = "Для этих настроек пока нет карточек. " +
        "Попробуй другие или добавь свои: Профиль → Мои карточки.",
    cantStartTitle = "Не получается начать игру",

    exit = "Выйти",
    truthChip = "правда",
    dareChip = "действие",
    backButton = "назад",
    nextButton = "дальше",
    finishButton = "завершить",
    showPhoto = "Показать фото",
    bottle = "Бутылка",

    testQuestions = listOf(
        "Женщины должны вступать в лесбийские отношения, чтобы противостоять патриархату",
        "Деньги важнее любви",
        "Ревность — признак настоящих чувств",
        "Дружба между мужчиной и женщиной невозможна",
        "Лучше горькая правда, чем сладкая ложь",
    ),
    testHeading = "Насколько сильно ты поддерживаешь феминистские идеи?",
    scaleLabels = listOf("консерватизм", "левые", "радикальные", "культурные", "справедливость"),
    verdictAgainst = "против",
    verdictNeutral = "нейтрально",
    verdictSupportive = "поддерживаешь",
    verdictVerySupportive = "полностью поддерживаешь",
    sectionOverall = "Общий балл",
    sectionScales = "Профиль по шкалам",
    sectionAnalysis = "Подробный анализ",
    analysisText = "Консерваторы, или антифеминисты, в целом поддерживают традиционные " +
        "гендерные роли и скептически относятся к феминистской активности. Либералы " +
        "добиваются равенства через реформы, а радикальные феминистки призывают " +
        "перестроить саму систему. Культурные феминистки делают упор на традиционно " +
        "женские ценности, а сторонники акцента на справедливости сосредоточены на " +
        "юридическом и экономическом равенстве.",
    startAgain = "пройти ещё раз",
    progress = { current, total -> "$current/$total" },

    cardsHeader = { n ->
        val noun = ruPlural(n, "карточка", "карточки", "карточек")
        "Карточки · $n"
    },
    tryAgain = "Попробовать снова",
    noCardsYet = "Пока нет карточек",
    noCardsHint = "Напиши свою правду или действие. После модерации она появится в играх других игроков.",
    onReview = "На проверке",
    badgeSafe = "Безопасная",
    badgeWild = "Дерзкая",
    deleteCardTitle = "Удалить карточку?",
    deleteCardMessage = "Она исчезнет из игр у всех игроков.",
    delete = "Удалить",
    cancel = "Отмена",
    newCardTitle = "Новая Правда или действие",
    truthPlaceholder = "Спроси о чём-нибудь честно…",
    darePlaceholder = "Попроси сделать…",
    addImage = "Добавить фото",
    removePhoto = "Убрать фото",
    moderationNote = "Карточки проверяют модераторы, прежде чем они появятся в играх других игроков.",
    save = "сохранить",
    publishErrorTitle = "Не удалось опубликовать карточку",

    profile = "Профиль",
    change = "изменить",
    logOut = "Выйти",
    name = "Имя",
    email = "E-mail",
    resetPassword = "Сбросить пароль",
    myCards = "Мои карточки",
    language = "Язык",
    resetUnavailable = "Сброс пароля пока недоступен. Появится в одном из следующих обновлений.",
    changeNickname = "Сменить никнейм",
    changeEmail = "Сменить e-mail",
    nicknameHint = "От 3 до 32 символов, латинские буквы и цифры",
    emailChangeHint = "Мы отправим сюда 6-значный код для подтверждения нового адреса",
    doesntMatchYet = "Пока не соответствует требованиям",
    saveAction = "Сохранить",
    cancelAction = "Отмена",
    systemLanguage = "Системный",

    errNetwork = "Проверь интернет-соединение и попробуй ещё раз",
    errUnauthorized = "Сессия истекла, войди снова",
    errDecoding = "Не удалось разобрать ответ сервера",
    errEmailTaken = "Аккаунт с этим e-mail уже существует. Войди вместо регистрации.",
    errUsernameTaken = "Этот никнейм уже занят",
    errInvalidCredentials = "Неверный e-mail или пароль",
    errEmailNotVerified = "Подтверди e-mail перед входом",
    errInvalidCode = "Неверный код, попробуй ещё раз",
    errTooManyAttempts = "Слишком много попыток. Запроси новый код.",
    errSendLimit = "Слишком много кодов отправлено. Попробуй через час.",
    errInvalidSetupToken = "Сессия регистрации истекла. Начни заново.",
    errMailDelivery = "Не удалось отправить письмо. Попробуй позже.",
    errImageTooLarge = "Изображение слишком большое (макс. 5 МБ)",
    errUnsupportedMedia = "Поддерживаются только изображения JPEG, PNG и WebP",
    errCardNotFound = "Карточка не найдена",
    errSessionNotFound = "Игра истекла. Начни новую.",
    errBadRequest = "Некорректный запрос",
    errForbidden = "Так делать нельзя",
    errNotFound = "Не найдено",
    errAlreadyExists = "Уже существует",
    errFileTooLarge = "Файл слишком большой",
    errRateLimited = "Слишком много попыток, попробуй позже",
    errServer = "Ошибка сервера, попробуй позже",
    errRequestFailed = { status -> "Ошибка запроса ($status)" },
)

/** Strings for the effective language tag ("en"/"ru"). */
fun stringsFor(tag: String): Strings = if (tag == "ru") ruStrings else enStrings

val LocalStrings = staticCompositionLocalOf { enStrings }

/** The current translations inside composition. */
@Composable
fun bulbStrings(): Strings = LocalStrings.current

/**
 * Current translations for non-composable layers (view models, services):
 * follows the process-wide language holder.
 */
fun currentStrings(): Strings = stringsFor(ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguageHolder.effectiveTag)
